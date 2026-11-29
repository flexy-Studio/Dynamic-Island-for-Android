package com.example.island.service

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.DynamicIslandApp
import com.example.MainActivity
import com.example.island.data.PermissionHelper
import com.example.island.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class IslandQuickSettingsTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        tileScope.launch {
            val app = applicationContext as? DynamicIslandApp ?: return@launch
            val settings = app.settingsRepository.settingsFlow.first()
            applyTileState(settings.isEnabled, settings.appLanguage)
        }
    }

    override fun onClick() {
        super.onClick()
        tileScope.launch {
            val app = applicationContext as? DynamicIslandApp ?: return@launch
            val snap = PermissionHelper.snapshot(app)
            val currentSettings = app.settingsRepository.settingsFlow.first()
            val targetEnabled = !currentSettings.isEnabled

            if (targetEnabled && !snap.hasOverlayPermission && !snap.hasAccessibilityService) {
                openMainAppForPermissions()
                applyTileState(false, currentSettings.appLanguage)
                return@launch
            }

            app.settingsRepository.updateSettings { it.copy(isEnabled = targetEnabled) }
            if (targetEnabled) {
                if (snap.hasOverlayPermission) {
                    DynamicIslandOverlayService.start(app)
                }
            } else {
                DynamicIslandOverlayService.stop(app)
            }
            applyTileState(targetEnabled, currentSettings.appLanguage)
        }
    }

    private fun applyTileState(enabled: Boolean, language: AppLanguage) {
        val tile = qsTile ?: return
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when (language) {
                AppLanguage.EN -> if (enabled) "Active" else "Off"
                AppLanguage.RU -> if (enabled) "Включён" else "Выключен"
            }
        }
        tile.updateTile()
    }

    private fun openMainAppForPermissions() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun requestTileSync(context: Context) {
            try {
                requestListeningState(
                    context,
                    ComponentName(context, IslandQuickSettingsTileService::class.java)
                )
            } catch (_: Throwable) {
            }
        }
    }
}
