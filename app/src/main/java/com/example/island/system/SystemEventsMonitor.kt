package com.example.island.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.telephony.TelephonyManager
import android.view.Display
import androidx.core.content.ContextCompat
import com.example.island.engine.CallControlDelegate
import com.example.island.engine.IslandStateEngine
import com.example.island.engine.TorchControlDelegate
import com.example.island.model.CallStatus
import com.example.island.model.IndicatorType
import com.example.island.model.IslandActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class SystemEventsMonitor(
    private val context: Context,
    private val engine: IslandStateEngine
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

    private var isStarted = false
    private var lastRingerMode: Int = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
    private var lastLowBatteryWarned = false
    private var lastBatteryPct = -1
    private var lastBatteryCharging = false
    private var lastTorchState = false
    private var lastNextAlarmTriggerMs: Long = -1L
    private var lastBluetoothEnabled: Boolean = false
    private var lastAirplaneModeEnabled: Boolean = false
    private var lastPowerSaveMode: Boolean = false
    private var lastVpnConnected: Boolean = false
    private var lastWifiConnected: Boolean = false
    private var lastHadInternet: Boolean = true
    private var activeCastDisplayId: Int? = null
    private var lastUnlockAnimRealtimeMs: Long = 0L
    private val openCameraIds = mutableSetOf<String>()
    private val maxTorchStrengthCache = HashMap<String, Int>(4)
    private val trackedNetworks = ConcurrentHashMap<Network, NetworkCapabilities>()
    private val networkEvalRunnable = Runnable { evaluateNetworkTransitions() }

    private fun resolveMaxTorchStrength(cameraId: String?): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || cameraId == null) return 1
        maxTorchStrengthCache[cameraId]?.let { return it }
        val resolved = try {
            val chars = cameraManager?.getCameraCharacteristics(cameraId)
            val max = chars?.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
            max.coerceAtLeast(1)
        } catch (_: Throwable) {
            1
        }
        maxTorchStrengthCache[cameraId] = resolved
        return resolved
    }

    private fun resolveCurrentTorchStrength(cameraId: String?): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || cameraId == null) return 1
        return try {
            cameraManager?.getTorchStrengthLevel(cameraId)?.coerceAtLeast(1) ?: 1
        } catch (_: Throwable) {
            1
        }
    }

    private val torchControlDelegate = object : TorchControlDelegate {
        override fun setTorchEnabled(cameraId: String?, enabled: Boolean) {
            val targetId = cameraId ?: runCatching { cameraManager?.cameraIdList?.firstOrNull() }.getOrNull() ?: return
            try {
                cameraManager?.setTorchMode(targetId, enabled)
            } catch (_: Throwable) {
            }
        }

        override fun setTorchStrength(cameraId: String?, level: Int) {
            val targetId = cameraId ?: runCatching { cameraManager?.cameraIdList?.firstOrNull() }.getOrNull() ?: return
            val maxLevel = resolveMaxTorchStrength(targetId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxLevel > 1) {
                try {
                    cameraManager?.turnOnTorchWithStrengthLevel(targetId, level.coerceIn(1, maxLevel))
                } catch (_: Throwable) {
                }
            }
        }
    }

    private val callControlDelegate = object : CallControlDelegate {
        override fun setMicrophoneMute(muted: Boolean) {
            try {
                audioManager?.isMicrophoneMute = muted
            } catch (_: Throwable) {
            }
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                Intent.ACTION_POWER_CONNECTED -> handlePowerConnected()
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> handleRingerChanged()
                "android.net.wifi.WIFI_AP_STATE_CHANGED" -> handleHotspotChanged(intent)
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> handleDndChanged()
                AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED -> handleNextAlarmChanged()
                BluetoothAdapter.ACTION_STATE_CHANGED -> handleBluetoothStateChanged(intent)
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> handleAirplaneModeChanged(intent)
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetoothConnected(intent)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleBluetoothDisconnected(intent)
                AudioManager.ACTION_HEADSET_PLUG -> handleWiredHeadset(intent)
                TelephonyManager.ACTION_PHONE_STATE_CHANGED -> handlePhoneState(intent)
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> handlePowerSaveChanged()
                Intent.ACTION_USER_PRESENT -> {
                    engine.updateEnvironment(locked = false, screenOff = false)
                    triggerUnlockIndicatorIfEnabled()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    engine.updateEnvironment(
                        locked = keyguardManager?.isKeyguardLocked == true,
                        screenOff = true
                    )
                }
                Intent.ACTION_SCREEN_ON -> {
                    val locked = keyguardManager?.isKeyguardLocked == true
                    engine.updateEnvironment(
                        locked = locked,
                        screenOff = false
                    )
                    if (!locked) {
                        triggerUnlockIndicatorIfEnabled()
                    }
                }
            }
        }
    }

    private fun triggerUnlockIndicatorIfEnabled() {
        if (!engine.uiState.value.settings.enableUnlockAnimation) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastUnlockAnimRealtimeMs < 1500L) return
        lastUnlockAnimRealtimeMs = now
        engine.showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.FACE_UNLOCK,
                title = "Face ID",
                accentColorArgb = 0xFF30D158
            ),
            durationMs = 2000L
        )
    }

    private fun scheduleNetworkEvaluation() {
        mainHandler.removeCallbacks(networkEvalRunnable)
        mainHandler.postDelayed(networkEvalRunnable, 120L)
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            connectivityManager?.getNetworkCapabilities(network)?.let {
                trackedNetworks[network] = it
            }
            scheduleNetworkEvaluation()
        }

        override fun onLost(network: Network) {
            trackedNetworks.remove(network)
            scheduleNetworkEvaluation()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            trackedNetworks[network] = networkCapabilities
            scheduleNetworkEvaluation()
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            val display = displayManager?.getDisplay(displayId) ?: return
            if (isCastDisplay(display)) {
                activeCastDisplayId = displayId
                val name = display.name?.takeIf { it.isNotBlank() } ?: "External Display"
                engine.onCastStateChanged(
                    active = true,
                    deviceName = name,
                    appName = "Screen Cast",
                    isMiracast = true,
                    id = "display_cast_$displayId",
                    isSimulated = false
                )
            }
        }

        override fun onDisplayRemoved(displayId: Int) {
            if (activeCastDisplayId == displayId) {
                activeCastDisplayId = null
                engine.onCastStateChanged(
                    active = false,
                    deviceName = "Screen Cast",
                    id = "display_cast_$displayId",
                    isSimulated = false
                )
            }
        }

        override fun onDisplayChanged(displayId: Int) = Unit
    }

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraAvailable(cameraId: String) {
            openCameraIds.remove(cameraId)
            engine.updatePrivacyStatus(cameraActive = openCameraIds.isNotEmpty())
        }

        override fun onCameraUnavailable(cameraId: String) {
            openCameraIds.add(cameraId)
            engine.updatePrivacyStatus(cameraActive = true)
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (lastTorchState == enabled) return
            lastTorchState = enabled
            val maxLevel = resolveMaxTorchStrength(cameraId)
            val currentLevel = if (enabled) resolveCurrentTorchStrength(cameraId) else 1
            engine.onTorchStateChanged(
                cameraId = cameraId,
                enabled = enabled,
                strengthLevel = currentLevel,
                maxStrengthLevel = maxLevel
            )
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            val maxLevel = resolveMaxTorchStrength(cameraId)
            engine.onTorchStrengthChanged(cameraId, newStrengthLevel, maxLevel)
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (lastTorchState) {
                lastTorchState = false
                engine.onTorchStateChanged(cameraId, false)
            }
        }
    }

    private val audioRecordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            val micActive = !configs.isNullOrEmpty()
            engine.updatePrivacyStatus(micActive = micActive)
        }
    }

    fun start() {
        if (isStarted) return
        isStarted = true
        engine.torchControlDelegate = torchControlDelegate
        engine.callControlDelegate = callControlDelegate

        lastNextAlarmTriggerMs = runCatching { alarmManager?.nextAlarmClock?.triggerTime ?: -1L }.getOrDefault(-1L)
        lastBluetoothEnabled = runCatching { bluetoothManager?.adapter?.isEnabled == true }.getOrDefault(false)
        lastAirplaneModeEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)
        lastPowerSaveMode = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        engine.updateEnvironment(
            locked = keyguardManager?.isKeyguardLocked == true,
            screenOff = powerManager?.isInteractive == false
        )
        syncInitialNetworkBaselines()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.net.wifi.WIFI_AP_STATE_CHANGED")
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(
            context,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        try {
            cameraManager?.registerAvailabilityCallback(cameraCallback, mainHandler)
        } catch (_: Throwable) {
        }

        try {
            cameraManager?.registerTorchCallback(torchCallback, mainHandler)
        } catch (_: Throwable) {
        }

        try {
            audioManager?.registerAudioRecordingCallback(audioRecordingCallback, mainHandler)
        } catch (_: Throwable) {
        }

        try {
            val netReq = NetworkRequest.Builder()
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            connectivityManager?.registerNetworkCallback(netReq, networkCallback)
        } catch (_: Throwable) {
        }

        try {
            displayManager?.registerDisplayListener(displayListener, mainHandler)
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        engine.torchControlDelegate = null
        engine.callControlDelegate = null
        try {
            context.unregisterReceiver(systemReceiver)
        } catch (_: Throwable) {
        }
        try {
            cameraManager?.unregisterAvailabilityCallback(cameraCallback)
        } catch (_: Throwable) {
        }
        try {
            cameraManager?.unregisterTorchCallback(torchCallback)
        } catch (_: Throwable) {
        }
        try {
            audioManager?.unregisterAudioRecordingCallback(audioRecordingCallback)
        } catch (_: Throwable) {
        }
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Throwable) {
        }
        mainHandler.removeCallbacks(networkEvalRunnable)
        trackedNetworks.clear()
        openCameraIds.clear()
        try {
            displayManager?.unregisterDisplayListener(displayListener)
        } catch (_: Throwable) {
        }
    }

    private fun handlePowerConnected() {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 100
        engine.showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.CHARGING,
                title = "Charging",
                batteryPercent = pct,
                progress = pct / 100f,
                accentColorArgb = 0xFF30D158
            ),
            durationMs = 3200L
        )
    }

    private fun handleNextAlarmChanged() {
        val info = runCatching { alarmManager?.nextAlarmClock }.getOrNull()
        val triggerMs = info?.triggerTime ?: -1L
        if (triggerMs <= System.currentTimeMillis()) {
            lastNextAlarmTriggerMs = -1L
            return
        }
        if (triggerMs == lastNextAlarmTriggerMs) return
        lastNextAlarmTriggerMs = triggerMs

        val formatted = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(triggerMs))
        engine.onAlarmSet(formatted)
    }

    private fun handleBatteryChanged(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        if (level < 0) return
        val pct = (level * 100) / scale
        if (pct == lastBatteryPct && isCharging == lastBatteryCharging) return
        lastBatteryPct = pct
        lastBatteryCharging = isCharging

        if (!isCharging && pct <= 20 && !lastLowBatteryWarned) {
            lastLowBatteryWarned = true
            engine.showSystemIndicator(
                IslandActivity.SystemIndicator(
                    type = IndicatorType.LOW_BATTERY,
                    title = "Low Battery",
                    batteryPercent = pct,
                    progress = pct / 100f,
                    accentColorArgb = 0xFFFF453A
                ),
                durationMs = 3200L
            )
        } else if (pct > 25 || isCharging) {
            lastLowBatteryWarned = false
        }
    }

    private fun handleRingerChanged() {
        val mode = audioManager?.ringerMode ?: return
        if (mode == lastRingerMode) return
        lastRingerMode = mode
        val indicator = when (mode) {
            AudioManager.RINGER_MODE_SILENT -> IslandActivity.SystemIndicator(
                type = IndicatorType.SILENT,
                title = "Silent",
                accentColorArgb = 0xFFFF453A
            )
            AudioManager.RINGER_MODE_VIBRATE -> IslandActivity.SystemIndicator(
                type = IndicatorType.VIBRATE,
                title = "Vibrate",
                accentColorArgb = 0xFFFF9F0A
            )
            else -> IslandActivity.SystemIndicator(
                type = IndicatorType.RINGER_NORMAL,
                title = "Ring",
                accentColorArgb = 0xFF30D158
            )
        }
        engine.showSystemIndicator(indicator, durationMs = 2400L)
    }

    private fun handleBluetoothStateChanged(intent: Intent) {
        val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
        when (state) {
            BluetoothAdapter.STATE_ON -> {
                if (!lastBluetoothEnabled) {
                    lastBluetoothEnabled = true
                    engine.onBluetoothPowerChanged(true)
                }
            }
            BluetoothAdapter.STATE_OFF -> {
                if (lastBluetoothEnabled) {
                    lastBluetoothEnabled = false
                    engine.onBluetoothPowerChanged(false)
                }
            }
        }
    }

    private fun handleAirplaneModeChanged(intent: Intent) {
        val enabled = intent.getBooleanExtra("state", false)
        if (enabled == lastAirplaneModeEnabled) return
        lastAirplaneModeEnabled = enabled
        engine.onAirplaneModeChanged(enabled)
    }

    private fun handleHotspotChanged(intent: Intent) {
        val state = intent.getIntExtra("wifi_state", -1)
        when (state) {
            13 -> engine.onHotspotStateChanged(true)
            11 -> engine.onHotspotStateChanged(false)
        }
    }

    private fun handleDndChanged() {
        val filter = notificationManager?.currentInterruptionFilter ?: return
        val isDnd = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        engine.onDndStateChanged(isDnd)
    }

    @SuppressLint("MissingPermission")
    private fun handleBluetoothConnected(intent: Intent) {
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val canReadBt = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        val name = if (canReadBt) {
            device?.name?.takeIf { it.isNotBlank() } ?: "Headphones"
        } else {
            "Bluetooth"
        }
        val batteryExtra = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
            .takeIf { it in 0..100 }

        engine.showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.BLUETOOTH_CONNECTED,
                title = name,
                subtitle = "Connected",
                batteryPercent = batteryExtra,
                accentColorArgb = 0xFF0A84FF
            ),
            durationMs = 3200L
        )
    }

    @SuppressLint("MissingPermission")
    private fun handleBluetoothDisconnected(intent: Intent) {
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val canReadBt = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        val name = if (canReadBt) device?.name?.takeIf { it.isNotBlank() } ?: "Bluetooth" else "Bluetooth"

        engine.showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.BLUETOOTH_DISCONNECTED,
                title = name,
                subtitle = "Disconnected",
                accentColorArgb = 0xFF8E8E93
            ),
            durationMs = 2400L
        )
    }

    private fun handleWiredHeadset(intent: Intent) {
        val plugged = intent.getIntExtra("state", -1)
        if (plugged == 1) {
            engine.showSystemIndicator(
                IslandActivity.SystemIndicator(
                    type = IndicatorType.BLUETOOTH_CONNECTED,
                    title = "Headphones",
                    subtitle = "Connected",
                    accentColorArgb = 0xFF0A84FF
                ),
                durationMs = 2500L
            )
        }
    }

    private fun handlePhoneState(intent: Intent) {
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        @Suppress("DEPRECATION")
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                engine.onCallStateChanged(
                    IslandActivity.Call(
                        callerName = number?.takeIf { it.isNotBlank() } ?: "Incoming Call",
                        callerSubtitle = "mobile",
                        status = CallStatus.INCOMING,
                        isSimulated = false
                    )
                )
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                val existing = engine.uiState.value.primaryActivity as? IslandActivity.Call
                val mutedNow = runCatching { audioManager?.isMicrophoneMute == true }.getOrDefault(false)
                engine.onCallStateChanged(
                    IslandActivity.Call(
                        callerName = existing?.callerName ?: number ?: "Active Call",
                        callerSubtitle = "Call",
                        status = CallStatus.ACTIVE,
                        startedAtMs = System.currentTimeMillis(),
                        isMicMuted = mutedNow,
                        isSimulated = false
                    )
                )
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                val existing = engine.uiState.value.primaryActivity
                if (existing is IslandActivity.Call && !existing.isSimulated) {
                    engine.onCallStateChanged(null)
                }
            }
        }
    }

    private fun handlePowerSaveChanged() {
        val enabled = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        if (enabled == lastPowerSaveMode) return
        lastPowerSaveMode = enabled
        engine.onBatterySaverChanged(enabled)
    }

    private fun syncInitialNetworkBaselines() {
        val (hasInternet, hasWifi, hasVpn) = readCurrentNetworkFlags()
        lastHadInternet = hasInternet
        lastWifiConnected = hasWifi
        lastVpnConnected = hasVpn
    }

    private fun evaluateNetworkTransitions() {
        val (hasInternet, hasWifi, hasVpn) = readCurrentNetworkFlags()

        if (hasVpn != lastVpnConnected) {
            lastVpnConnected = hasVpn
            engine.onVpnStateChanged(hasVpn)
        }

        if (hasWifi && !lastWifiConnected) {
            lastWifiConnected = true
            lastHadInternet = hasInternet
            engine.onWifiStateChanged(connected = true, ssid = resolveWifiSsid())
        } else if (!hasWifi && lastWifiConnected) {
            lastWifiConnected = false
            if (!hasInternet) {
                lastHadInternet = false
                engine.onNetworkLost()
            }
        } else if (!hasInternet && lastHadInternet) {
            lastHadInternet = false
            engine.onNetworkLost()
        } else if (hasInternet && !lastHadInternet) {
            lastHadInternet = true
            if (hasWifi) {
                engine.onWifiStateChanged(connected = true, ssid = resolveWifiSsid())
            }
        }
    }

    private fun readCurrentNetworkFlags(): Triple<Boolean, Boolean, Boolean> {
        val cm = connectivityManager ?: return Triple(false, false, false)
        var hasInternet = false
        var hasWifi = false
        var hasVpn = false
        try {
            val active = cm.activeNetwork
            val activeCaps = active?.let { trackedNetworks[it] ?: cm.getNetworkCapabilities(it) }
            if (activeCaps != null) {
                hasInternet = activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                hasWifi = activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                hasVpn = activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            }
            if (trackedNetworks.isNotEmpty()) {
                for (caps in trackedNetworks.values) {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                        hasVpn = true
                    }
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    ) {
                        hasWifi = true
                        hasInternet = true
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val allNetworks = cm.allNetworks
                for (net in allNetworks) {
                    val caps = cm.getNetworkCapabilities(net) ?: continue
                    trackedNetworks[net] = caps
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                        hasVpn = true
                    }
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    ) {
                        hasWifi = true
                        hasInternet = true
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return Triple(hasInternet, hasWifi, hasVpn)
    }

    private fun resolveWifiSsid(): String? {
        return try {
            @Suppress("DEPRECATION")
            val raw = wifiManager?.connectionInfo?.ssid?.trim()?.removeSurrounding("\"")
            if (raw.isNullOrBlank() || raw.equals("<unknown ssid>", ignoreCase = true)) null else raw
        } catch (_: Throwable) {
            null
        }
    }

    private fun isCastDisplay(display: Display): Boolean {
        if (display.displayId == Display.DEFAULT_DISPLAY) return false
        val nameLower = display.name?.lowercase().orEmpty()
        if (nameLower.contains("screenrec") ||
            nameLower.contains("smartcapture") ||
            nameLower.contains("screen capture") ||
            nameLower.contains("screen_rec") ||
            nameLower.contains("recorder")
        ) {
            return false
        }
        val flags = display.flags
        val isPresentation = (flags and Display.FLAG_PRESENTATION) != 0
        return isPresentation ||
            nameLower.contains("cast") ||
            nameLower.contains("wireless") ||
            nameLower.contains("smart view") ||
            nameLower.contains("miracast")
    }
}
