package com.example

import android.app.Application
import com.example.utils.AppContainer
import org.osmdroid.config.Configuration
import java.io.File

class MuteMapApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.createChannels()

        // Configure osmdroid using private app cache directory (no external storage permission needed)
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = packageName
        val osmBase = File(cacheDir, "osmdroid").apply { mkdirs() }
        osmConfig.osmdroidBasePath = osmBase
        osmConfig.osmdroidTileCache = File(osmBase, "tiles").apply { mkdirs() }
    }
}
