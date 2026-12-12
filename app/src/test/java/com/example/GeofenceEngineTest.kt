package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsDataStore
import com.example.database.MuteMapDatabase
import com.example.geofence.GeofenceEngine
import com.example.model.LocationCategory
import com.example.model.SavedLocation
import com.example.model.SoundMode
import com.example.repository.LocationRepository
import com.example.repository.SettingsRepository
import com.example.service.SoundChangeResult
import com.example.service.SystemAudioController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeSystemAudioController(
    var currentMode: SoundMode = SoundMode.NORMAL,
    var dndAccessGranted: Boolean = true
) : SystemAudioController {
    val appliedHistory = mutableListOf<SoundMode>()

    override fun getCurrentSoundMode(): SoundMode = currentMode

    override fun isDndAccessGranted(): Boolean = dndAccessGranted

    override fun applySoundMode(mode: SoundMode): SoundChangeResult {
        if ((mode == SoundMode.SILENT || currentMode == SoundMode.SILENT) && !dndAccessGranted) {
            return SoundChangeResult.DndPermissionRequired(mode)
        }
        currentMode = mode
        appliedHistory.add(mode)
        return SoundChangeResult.Success(mode)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeofenceEngineTest {

    private lateinit var context: Context
    private lateinit var database: MuteMapDatabase
    private lateinit var locationRepository: LocationRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var audioController: FakeSystemAudioController
    private lateinit var engine: GeofenceEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, MuteMapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        locationRepository = LocationRepository(database.locationDao())
        settingsRepository = SettingsRepository(SettingsDataStore(context))
        audioController = FakeSystemAudioController(
            currentMode = SoundMode.NORMAL,
            dndAccessGranted = true
        )
        engine = GeofenceEngine(
            locationRepository = locationRepository,
            settingsRepository = settingsRepository,
            audioController = audioController,
            notificationHelper = null
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `add edit and delete location persists properly`() = runTest {
        val insertedId = locationRepository.saveLocation(
            SavedLocation(
                name = "Grand Mosque",
                category = LocationCategory.MOSQUE,
                latitude = 23.8103,
                longitude = 90.4125,
                radiusMeters = 150,
                soundMode = SoundMode.SILENT
            )
        )
        var all = locationRepository.observeAllLocations().first()
        assertEquals(1, all.size)
        assertEquals("Grand Mosque", all.first().name)

        // Edit
        locationRepository.saveLocation(
            all.first().copy(name = "Central Mosque", radiusMeters = 250, soundMode = SoundMode.VIBRATE)
        )
        all = locationRepository.observeAllLocations().first()
        assertEquals("Central Mosque", all.first().name)
        assertEquals(250, all.first().radiusMeters)
        assertEquals(SoundMode.VIBRATE, all.first().soundMode)

        // Delete
        locationRepository.deleteLocation(insertedId)
        all = locationRepository.observeAllLocations().first()
        assertTrue(all.isEmpty())
    }

    @Test
    fun `entering and exiting single zone switches and restores original sound mode`() = runTest {
        val mosqueId = locationRepository.saveLocation(
            SavedLocation(
                name = "Mosque",
                category = LocationCategory.MOSQUE,
                latitude = 37.422,
                longitude = -122.084,
                radiusMeters = 100,
                soundMode = SoundMode.SILENT
            )
        )

        audioController.currentMode = SoundMode.NORMAL
        engine.onGeofenceEntered(listOf(mosqueId))

        assertEquals(SoundMode.SILENT, audioController.currentMode)
        val sessionAfterEnter = settingsRepository.getSessionStateSync()
        assertTrue(sessionAfterEnter.isSessionActive)
        assertEquals(SoundMode.NORMAL, sessionAfterEnter.originalSoundMode)

        // Duplicate entry should not overwrite original sound mode
        engine.onGeofenceEntered(listOf(mosqueId))
        assertEquals(SoundMode.NORMAL, settingsRepository.getSessionStateSync().originalSoundMode)

        // Exit restores Normal and clears session
        engine.onGeofenceExited(listOf(mosqueId))
        assertEquals(SoundMode.NORMAL, audioController.currentMode)
        val sessionAfterExit = settingsRepository.getSessionStateSync()
        assertFalse(sessionAfterExit.isSessionActive)
        assertNull(sessionAfterExit.originalSoundMode)
    }

    @Test
    fun `overlapping office and mosque zones preserve original mode and prioritize silent`() = runTest {
        val officeId = locationRepository.saveLocation(
            SavedLocation(
                name = "Office",
                category = LocationCategory.OFFICE,
                latitude = 37.422,
                longitude = -122.084,
                radiusMeters = 200,
                soundMode = SoundMode.VIBRATE
            )
        )
        val mosqueId = locationRepository.saveLocation(
            SavedLocation(
                name = "Prayer Room",
                category = LocationCategory.MOSQUE,
                latitude = 37.4221,
                longitude = -122.0841,
                radiusMeters = 75,
                soundMode = SoundMode.SILENT
            )
        )

        audioController.currentMode = SoundMode.NORMAL

        // Enter Office -> Vibrate, original = Normal
        engine.onGeofenceEntered(listOf(officeId))
        assertEquals(SoundMode.VIBRATE, audioController.currentMode)
        assertEquals(SoundMode.NORMAL, settingsRepository.getSessionStateSync().originalSoundMode)

        // Enter Mosque while still inside Office -> Silent, original MUST stay Normal
        engine.onGeofenceEntered(listOf(mosqueId))
        assertEquals(SoundMode.SILENT, audioController.currentMode)
        assertEquals(SoundMode.NORMAL, settingsRepository.getSessionStateSync().originalSoundMode)

        // Exit Mosque while still in Office -> switches to Office's Vibrate
        engine.onGeofenceExited(listOf(mosqueId))
        assertEquals(SoundMode.VIBRATE, audioController.currentMode)
        assertTrue(settingsRepository.getSessionStateSync().isSessionActive)

        // Exit Office -> restores original Normal
        engine.onGeofenceExited(listOf(officeId))
        assertEquals(SoundMode.NORMAL, audioController.currentMode)
        assertFalse(settingsRepository.getSessionStateSync().isSessionActive)
    }

    @Test
    fun `manual sound change inside zone is not overwritten on exit`() = runTest {
        val libraryId = locationRepository.saveLocation(
            SavedLocation(
                name = "City Library",
                category = LocationCategory.LIBRARY,
                latitude = 37.42,
                longitude = -122.08,
                radiusMeters = 100,
                soundMode = SoundMode.SILENT
            )
        )

        audioController.currentMode = SoundMode.NORMAL
        engine.onGeofenceEntered(listOf(libraryId))
        assertEquals(SoundMode.SILENT, audioController.currentMode)

        // User manually changes phone to VIBRATE while inside library
        audioController.currentMode = SoundMode.VIBRATE

        // User exits library: MuteMap must respect manual override and NOT snap back to NORMAL
        engine.onGeofenceExited(listOf(libraryId))
        assertEquals(SoundMode.VIBRATE, audioController.currentMode)
        assertFalse(settingsRepository.getSessionStateSync().isSessionActive)
    }

    @Test
    fun `missing DND permission prevents fake silent switch and clears fresh session`() = runTest {
        val cinemaId = locationRepository.saveLocation(
            SavedLocation(
                name = "Cinema",
                category = LocationCategory.CINEMA,
                latitude = 37.42,
                longitude = -122.08,
                radiusMeters = 120,
                soundMode = SoundMode.SILENT
            )
        )

        audioController.currentMode = SoundMode.NORMAL
        audioController.dndAccessGranted = false

        engine.onGeofenceEntered(listOf(cinemaId))

        assertEquals(SoundMode.NORMAL, audioController.currentMode)
        assertFalse(settingsRepository.getSessionStateSync().isSessionActive)
        assertTrue(locationRepository.getActiveZoneIdsSync().isEmpty())
    }

    @Test
    fun `boot reconciliation restores original mode and clears stale active zones`() = runTest {
        val officeId = locationRepository.saveLocation(
            SavedLocation(
                name = "Office",
                category = LocationCategory.OFFICE,
                latitude = 37.42,
                longitude = -122.08,
                radiusMeters = 150,
                soundMode = SoundMode.VIBRATE
            )
        )

        audioController.currentMode = SoundMode.NORMAL
        engine.onGeofenceEntered(listOf(officeId))
        assertEquals(SoundMode.VIBRATE, audioController.currentMode)

        // Simulate device reboot reconciliation
        engine.reconcileStateAfterBoot()
        assertEquals(SoundMode.NORMAL, audioController.currentMode)
        assertTrue(locationRepository.getActiveZoneIdsSync().isEmpty())
        assertFalse(settingsRepository.getSessionStateSync().isSessionActive)
    }
}
