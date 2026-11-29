package com.example

import android.app.Application
import com.example.island.data.SettingsRepository
import com.example.island.engine.IslandStateEngine
import com.example.island.system.SystemEventsMonitor

class DynamicIslandApp : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var islandStateEngine: IslandStateEngine
        private set

    private var systemEventsMonitor: SystemEventsMonitor? = null
    private val activeMonitorHolders = mutableSetOf<String>()

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        islandStateEngine = IslandStateEngine(this, settingsRepository)
    }

    @Synchronized
    fun setSystemMonitorActive(holder: String, active: Boolean) {
        if (active) {
            activeMonitorHolders.add(holder)
            if (systemEventsMonitor == null) {
                systemEventsMonitor = SystemEventsMonitor(this, islandStateEngine)
            }
            systemEventsMonitor?.start()
        } else {
            activeMonitorHolders.remove(holder)
            if (activeMonitorHolders.isEmpty()) {
                systemEventsMonitor?.stop()
                systemEventsMonitor = null
            }
        }
    }
}
