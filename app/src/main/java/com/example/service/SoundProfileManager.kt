package com.example.service

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import com.example.model.SoundMode

sealed interface SoundChangeResult {
    data class Success(val appliedMode: SoundMode) : SoundChangeResult
    data class DndPermissionRequired(val requestedMode: SoundMode) : SoundChangeResult
    data class Error(val message: String) : SoundChangeResult
}

interface SystemAudioController {
    fun getCurrentSoundMode(): SoundMode
    fun isDndAccessGranted(): Boolean
    fun applySoundMode(mode: SoundMode): SoundChangeResult
}

class SoundProfileManager(private val context: Context) : SystemAudioController {

    private val audioManager: AudioManager
        get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val notificationManager: NotificationManager
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    override fun isDndAccessGranted(): Boolean {
        return notificationManager.isNotificationPolicyAccessGranted
    }

    override fun getCurrentSoundMode(): SoundMode {
        return SoundMode.fromRingerMode(audioManager.ringerMode)
    }

    override fun applySoundMode(mode: SoundMode): SoundChangeResult {
        val currentMode = getCurrentSoundMode()
        val requiresPolicyAccess = mode == SoundMode.SILENT || currentMode == SoundMode.SILENT
        if (requiresPolicyAccess && !isDndAccessGranted()) {
            return SoundChangeResult.DndPermissionRequired(mode)
        }

        return try {
            audioManager.ringerMode = mode.toRingerMode()
            val verifiedMode = getCurrentSoundMode()
            if (verifiedMode != mode && !isDndAccessGranted()) {
                SoundChangeResult.DndPermissionRequired(mode)
            } else {
                SoundChangeResult.Success(mode)
            }
        } catch (se: SecurityException) {
            SoundChangeResult.DndPermissionRequired(mode)
        } catch (e: Exception) {
            SoundChangeResult.Error(e.localizedMessage ?: "Failed to change device sound profile")
        }
    }

    fun openDndAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
