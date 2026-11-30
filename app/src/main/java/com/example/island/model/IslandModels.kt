package com.example.island.model

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap

enum class AppLanguage(val code: String) {
    RU("ru"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RU
        }
    }
}

enum class IslandEventWidthKey(
    val storageKey: String,
    val defaultWidthDp: Float,
    val minWidthDp: Float,
    val maxWidthDp: Float,
    val titleRu: String,
    val subtitleRu: String,
    val titleEn: String,
    val subtitleEn: String
) {
    TORCH(
        storageKey = "torch",
        defaultWidthDp = 186f,
        minWidthDp = 156f,
        maxWidthDp = 320f,
        titleRu = "Фонарик",
        subtitleRu = "Вкл / Выкл и компактный индикатор",
        titleEn = "Flashlight",
        subtitleEn = "On / Off and compact indicator"
    ),
    DND(
        storageKey = "dnd",
        defaultWidthDp = 186f,
        minWidthDp = 156f,
        maxWidthDp = 320f,
        titleRu = "Не беспокоить",
        subtitleRu = "Иконка луны и статус On / Off",
        titleEn = "Do Not Disturb",
        subtitleEn = "Moon icon and On / Off status"
    ),
    SILENT(
        storageKey = "silent",
        defaultWidthDp = 198f,
        minWidthDp = 160f,
        maxWidthDp = 320f,
        titleRu = "Без звука и вибрация",
        subtitleRu = "Silent, Vibrate и обычный режим",
        titleEn = "Silent & Vibrate",
        subtitleEn = "Silent, Vibrate, and Ring modes"
    ),
    ALARM(
        storageKey = "alarm",
        defaultWidthDp = 196f,
        minWidthDp = 160f,
        maxWidthDp = 320f,
        titleRu = "Будильник",
        subtitleRu = "Время установленного будильника",
        titleEn = "Alarm",
        subtitleEn = "Scheduled alarm time"
    ),
    AIRPLANE(
        storageKey = "airplane",
        defaultWidthDp = 216f,
        minWidthDp = 180f,
        maxWidthDp = 330f,
        titleRu = "Режим полёта",
        subtitleRu = "Самолёт и статус On / Off",
        titleEn = "Airplane",
        subtitleEn = "Plane icon and On / Off status"
    ),
    HOTSPOT(
        storageKey = "hotspot",
        defaultWidthDp = 214f,
        minWidthDp = 178f,
        maxWidthDp = 330f,
        titleRu = "Точка доступа",
        subtitleRu = "Hotspot и статус On / Off",
        titleEn = "Hotspot",
        subtitleEn = "Hotspot icon and status"
    ),
    BLUETOOTH_POWER(
        storageKey = "bt_power",
        defaultWidthDp = 216f,
        minWidthDp = 180f,
        maxWidthDp = 330f,
        titleRu = "Bluetooth (вкл / выкл)",
        subtitleRu = "Переключение адаптера Bluetooth",
        titleEn = "Bluetooth (On / Off)",
        subtitleEn = "Bluetooth adapter toggle"
    ),
    BLUETOOTH_DEVICE(
        storageKey = "bt_device",
        defaultWidthDp = 296f,
        minWidthDp = 220f,
        maxWidthDp = 360f,
        titleRu = "Bluetooth-наушники",
        subtitleRu = "Название устройства и кольцо заряда",
        titleEn = "Bluetooth Headphones",
        subtitleEn = "Device name and battery ring"
    ),
    CHARGING(
        storageKey = "charging",
        defaultWidthDp = 224f,
        minWidthDp = 176f,
        maxWidthDp = 340f,
        titleRu = "Зарядка батареи",
        subtitleRu = "Подключение кабеля и процент",
        titleEn = "Battery Charging",
        subtitleEn = "Cable connection and percentage"
    ),
    LOW_BATTERY(
        storageKey = "low_battery",
        defaultWidthDp = 304f,
        minWidthDp = 230f,
        maxWidthDp = 360f,
        titleRu = "Низкий заряд",
        subtitleRu = "Предупреждение Low Battery и %",
        titleEn = "Low Battery",
        subtitleEn = "Low Battery alert and %"
    ),
    FACE_UNLOCK(
        storageKey = "face_unlock",
        defaultWidthDp = 156f,
        minWidthDp = 140f,
        maxWidthDp = 240f,
        titleRu = "Разблокировка (замок)",
        subtitleRu = "Анимация открытия замка",
        titleEn = "Screen Unlock (Lock)",
        subtitleEn = "Padlock unlock animation"
    ),
    FIND_MY(
        storageKey = "find_my",
        defaultWidthDp = 224f,
        minWidthDp = 178f,
        maxWidthDp = 330f,
        titleRu = "Поиск устройства",
        subtitleRu = "Радар Find My",
        titleEn = "Find My Device",
        subtitleEn = "Find My radar pulse"
    ),
    PRIVACY(
        storageKey = "privacy",
        defaultWidthDp = 220f,
        minWidthDp = 178f,
        maxWidthDp = 330f,
        titleRu = "Камера и микрофон",
        subtitleRu = "Индикатор доступа к сенсорам",
        titleEn = "Camera & Microphone",
        subtitleEn = "Sensor access indicator"
    ),
    ACTION_CONFIRMED(
        storageKey = "action_confirmed",
        defaultWidthDp = 224f,
        minWidthDp = 180f,
        maxWidthDp = 330f,
        titleRu = "Подтверждение действия",
        subtitleRu = "Статус Sent / Downloaded",
        titleEn = "Action Confirmed",
        subtitleEn = "Sent / Downloaded status"
    ),
    RECORDING_SAVED(
        storageKey = "recording_saved",
        defaultWidthDp = 296f,
        minWidthDp = 220f,
        maxWidthDp = 350f,
        titleRu = "Запись сохранена",
        subtitleRu = "Уведомление о сохранении диктофона",
        titleEn = "Recording Saved",
        subtitleEn = "Voice memo saved notice"
    ),
    NOTIFICATION_TOAST(
        storageKey = "notification_toast",
        defaultWidthDp = 356f,
        minWidthDp = 220f,
        maxWidthDp = 380f,
        titleRu = "Уведомления (полные)",
        subtitleRu = "Баннер с заголовком, текстом и кнопкой",
        titleEn = "Notifications (Full)",
        subtitleEn = "Banner with title, body, and actions"
    ),
    NOTIFICATION_COMPACT(
        storageKey = "notification_compact",
        defaultWidthDp = 292f,
        minWidthDp = 200f,
        maxWidthDp = 350f,
        titleRu = "Уведомления (иконка и имя)",
        subtitleRu = "Компактный режим без текста сообщения",
        titleEn = "Notifications (Icon & App)",
        subtitleEn = "Compact mode without message text"
    ),
    MEDIA(
        storageKey = "media",
        defaultWidthDp = 140f,
        minWidthDp = 128f,
        maxWidthDp = 280f,
        titleRu = "Медиаплеер",
        subtitleRu = "Обложка и волна в свернутом виде",
        titleEn = "Media Player",
        subtitleEn = "Artwork and waveform in compact pill"
    ),
    NAVIGATION(
        storageKey = "navigation",
        defaultWidthDp = 212f,
        minWidthDp = 174f,
        maxWidthDp = 330f,
        titleRu = "Навигация (карты)",
        subtitleRu = "Стрелка манёвра и расстояние",
        titleEn = "Navigation (Maps)",
        subtitleEn = "Turn maneuver arrow and distance"
    ),
    CALL(
        storageKey = "call",
        defaultWidthDp = 228f,
        minWidthDp = 184f,
        maxWidthDp = 340f,
        titleRu = "Звонок",
        subtitleRu = "Таймер разговора и спектр",
        titleEn = "Phone Call",
        subtitleEn = "Call timer and live waveform"
    ),
    TIMER(
        storageKey = "timer",
        defaultWidthDp = 192f,
        minWidthDp = 164f,
        maxWidthDp = 320f,
        titleRu = "Таймер",
        subtitleRu = "Кольцо и обратный отсчёт",
        titleEn = "Timer",
        subtitleEn = "Progress ring and countdown"
    ),
    DOWNLOAD(
        storageKey = "download",
        defaultWidthDp = 204f,
        minWidthDp = 168f,
        maxWidthDp = 320f,
        titleRu = "Загрузки",
        subtitleRu = "Кольцо прогресса с процентом",
        titleEn = "Downloads",
        subtitleEn = "Progress ring with percentage"
    ),
    SCREEN_RECORDING(
        storageKey = "screen_rec",
        defaultWidthDp = 196f,
        minWidthDp = 164f,
        maxWidthDp = 320f,
        titleRu = "Запись экрана",
        subtitleRu = "Индикатор записи и время",
        titleEn = "Screen Recording",
        subtitleEn = "Recording indicator and timer"
    ),
    VOICE_MEMO(
        storageKey = "voice_memo",
        defaultWidthDp = 208f,
        minWidthDp = 170f,
        maxWidthDp = 320f,
        titleRu = "Диктофон",
        subtitleRu = "Волна записи и длительность",
        titleEn = "Voice Memo",
        subtitleEn = "Recording wave and duration"
    ),
    STOPWATCH(
        storageKey = "stopwatch",
        defaultWidthDp = 204f,
        minWidthDp = 166f,
        maxWidthDp = 320f,
        titleRu = "Секундомер",
        subtitleRu = "Вспышка запуска и компактный хронометр",
        titleEn = "Stopwatch",
        subtitleEn = "Start flash and compact chronometer"
    ),
    VPN(
        storageKey = "vpn",
        defaultWidthDp = 224f,
        minWidthDp = 186f,
        maxWidthDp = 330f,
        titleRu = "VPN статус",
        subtitleRu = "Защищённое подключение и отключение",
        titleEn = "VPN Status",
        subtitleEn = "Protected connection and disconnect"
    ),
    WIFI(
        storageKey = "wifi",
        defaultWidthDp = 268f,
        minWidthDp = 196f,
        maxWidthDp = 350f,
        titleRu = "Wi-Fi и сеть",
        subtitleRu = "Подключение Wi-Fi или потеря интернета",
        titleEn = "Wi-Fi & Network",
        subtitleEn = "Wi-Fi connected or offline alert"
    ),
    BATTERY_SAVER(
        storageKey = "battery_saver",
        defaultWidthDp = 286f,
        minWidthDp = 216f,
        maxWidthDp = 350f,
        titleRu = "Энергосбережение",
        subtitleRu = "Включение и отключение Battery Saver",
        titleEn = "Battery Saver",
        subtitleEn = "Battery Saver On / Off flash"
    ),
    CAST(
        storageKey = "cast",
        defaultWidthDp = 300f,
        minWidthDp = 212f,
        maxWidthDp = 350f,
        titleRu = "Трансляция экрана",
        subtitleRu = "Вспышка и компактный пилл Cast",
        titleEn = "Screen Cast",
        subtitleEn = "Cast flash and compact pill"
    ),
    QUICK_SHARE(
        storageKey = "quick_share",
        defaultWidthDp = 308f,
        minWidthDp = 220f,
        maxWidthDp = 360f,
        titleRu = "Quick Share",
        subtitleRu = "Быстрая передача файлов рядом",
        titleEn = "Quick Share",
        subtitleEn = "Nearby file transfer alert"
    );

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.EN) titleEn else titleRu

    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.EN) subtitleEn else subtitleRu

    companion object {
        val defaultWidths: Map<IslandEventWidthKey, Float> by lazy {
            entries.associateWith { it.defaultWidthDp }
        }
    }
}

enum class IslandBezelStyle(
    val id: String,
    val cornerRadiusDp: Float,
    val opacity: Float
) {
    PILL("pill", 22f, 1.0f),
    SOFT_CAPSULE("soft_capsule", 18f, 0.94f),
    SQUIRCLE("squircle", 12f, 0.88f),
    SMOKED_GLASS("smoked_glass", 20f, 0.72f);

    companion object {
        fun matchingOrNull(cornerRadiusDp: Float, opacity: Float): IslandBezelStyle? {
            return entries.firstOrNull {
                kotlin.math.abs(it.cornerRadiusDp - cornerRadiusDp) < 0.6f &&
                    kotlin.math.abs(it.opacity - opacity) < 0.025f
            }
        }
    }
}

data class IslandSettings(
    val isEnabled: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.RU,
    val hasSelectedLanguage: Boolean = false,
    val offsetXdp: Float = 0f,
    val offsetYdp: Float = 6f,
    val pillWidthDp: Float = 124f,
    val pillHeightDp: Float = 36f,
    val cornerRadiusDp: Float = 22f,
    val islandOpacity: Float = 1.0f,
    val hideWhenIdle: Boolean = false,
    val hideInLandscape: Boolean = true,
    val hideInFullscreenApps: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val swapTapAndLongPress: Boolean = false,
    val enableHaptics: Boolean = true,
    val enableNotifications: Boolean = true,
    val autoHideNotifications: Boolean = true,
    val notificationAutoHideSeconds: Int = 6,
    val notificationShowFullContent: Boolean = true,
    val enableMediaPlayer: Boolean = true,
    val enableCalls: Boolean = true,
    val enableSystemIndicators: Boolean = true,
    val enablePrivacyIndicators: Boolean = true,
    val enableUnlockAnimation: Boolean = true,
    val enableEventOutline: Boolean = true,
    val outlineUseEventColor: Boolean = true,
    val outlineCustomColorArgb: Long = 0xFF0A84FF,
    val eventOutlineWidthDp: Float = 1.0f,
    val islandSpringiness: Float = 0.65f,
    val eventWidthsDp: Map<IslandEventWidthKey, Float> = IslandEventWidthKey.defaultWidths,
    val blacklistedPackages: Set<String> = emptySet(),
    val priorityPackages: Set<String> = emptySet()
) {
    fun widthFor(key: IslandEventWidthKey): Float {
        return (eventWidthsDp[key] ?: key.defaultWidthDp).coerceIn(key.minWidthDp, key.maxWidthDp)
    }

    fun withEventWidth(key: IslandEventWidthKey, widthDp: Float): IslandSettings {
        val clamped = widthDp.coerceIn(key.minWidthDp, key.maxWidthDp)
        return copy(eventWidthsDp = eventWidthsDp + (key to clamped))
    }

    fun effectiveCornerRadiusDp(): Float = cornerRadiusDp.coerceIn(8f, 32f)

    fun effectiveOpacity(): Float = islandOpacity.coerceIn(0.45f, 1.0f)
}

enum class IslandPresentationMode {
    HIDDEN,
    IDLE,
    COMPACT,
    SPLIT,
    TOAST,
    EXPANDED
}

enum class CallStatus {
    INCOMING,
    OUTGOING,
    ACTIVE
}

enum class ManeuverDirection {
    STRAIGHT,
    LEFT,
    RIGHT,
    SLIGHT_LEFT,
    SLIGHT_RIGHT,
    U_TURN,
    ROUNDABOUT,
    ARRIVED
}

enum class IndicatorType {
    CHARGING,
    LOW_BATTERY,
    SILENT,
    VIBRATE,
    RINGER_NORMAL,
    BLUETOOTH_ON,
    BLUETOOTH_OFF,
    BLUETOOTH_CONNECTED,
    BLUETOOTH_DISCONNECTED,
    AIRPLANE_ON,
    AIRPLANE_OFF,
    FACE_UNLOCK,
    PRIVACY_MIC,
    PRIVACY_CAMERA,
    TORCH_ON,
    TORCH_OFF,
    HOTSPOT_ON,
    HOTSPOT_OFF,
    DND_ON,
    DND_OFF,
    ALARM_SET,
    ACTION_CONFIRMED,
    RECORDING_SAVED,
    FIND_MY,
    STOPWATCH_START,
    VPN_ON,
    VPN_OFF,
    WIFI_CONNECTED,
    WIFI_LOST,
    BATTERY_SAVER_ON,
    BATTERY_SAVER_OFF,
    CAST_STARTED,
    CAST_STOPPED,
    QUICK_SHARE
}

data class NotificationActionItem(
    val title: String,
    val actionIntent: PendingIntent? = null,
    val remoteInput: RemoteInput? = null,
    val isSimulatedReply: Boolean = false
) {
    val isReplyAction: Boolean
        get() = remoteInput != null || isSimulatedReply
}

sealed interface IslandActivity {
    val id: String
    val isSimulated: Boolean get() = false

    data class Media(
        override val id: String = "media",
        val trackTitle: String,
        val artist: String,
        val albumArt: Bitmap? = null,
        val accentColorArgb: Long = 0xFF0A84FF,
        val isPlaying: Boolean = true,
        val positionMs: Long = 0L,
        val durationMs: Long = 180_000L,
        val audioDeviceName: String = "Speaker",
        val packageName: String = "",
        val contentIntent: PendingIntent? = null,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class Notification(
        override val id: String,
        val packageName: String,
        val appName: String,
        val appIcon: Bitmap? = null,
        val title: String,
        val text: String,
        val timestampMs: Long = System.currentTimeMillis(),
        val accentColorArgb: Long = 0xFF0A84FF,
        val contentIntent: PendingIntent? = null,
        val actions: List<NotificationActionItem> = emptyList(),
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class Navigation(
        override val id: String,
        val appName: String,
        val packageName: String,
        val distanceText: String,
        val instruction: String,
        val etaText: String = "",
        val direction: ManeuverDirection = ManeuverDirection.STRAIGHT,
        val maneuverIcon: Bitmap? = null,
        val accentColorArgb: Long = 0xFF30D158,
        val contentIntent: PendingIntent? = null,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class DownloadProgress(
        override val id: String,
        val appName: String,
        val packageName: String = "",
        val title: String,
        val subtitle: String,
        val appIcon: Bitmap? = null,
        val progress: Int,
        val max: Int,
        val isIndeterminate: Boolean = false,
        val accentColorArgb: Long = 0xFF0A84FF,
        val contentIntent: PendingIntent? = null,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class Call(
        override val id: String = "call",
        val callerName: String,
        val callerSubtitle: String,
        val status: CallStatus,
        val startedAtMs: Long = System.currentTimeMillis(),
        val durationSec: Long = 0L,
        val isMicMuted: Boolean = false,
        val packageName: String = "",
        val contentIntent: PendingIntent? = null,
        val answerIntent: PendingIntent? = null,
        val declineIntent: PendingIntent? = null,
        val hangUpIntent: PendingIntent? = null,
        val muteIntent: PendingIntent? = null,
        val isVoipCall: Boolean = false,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class Timer(
        override val id: String = "timer",
        val label: String = "Timer",
        val remainingMs: Long,
        val totalMs: Long,
        val isPaused: Boolean = false,
        val packageName: String = "",
        val contentIntent: PendingIntent? = null,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class Torch(
        override val id: String = "torch",
        val cameraId: String? = null,
        val isOn: Boolean = true,
        val strengthLevel: Int = 3,
        val maxStrengthLevel: Int = 5,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class ScreenRecording(
        override val id: String = "screen_rec",
        val durationSec: Long = 0L,
        val stopIntent: PendingIntent? = null,
        val packageName: String = "",
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class VoiceMemo(
        override val id: String = "voice_memo",
        val label: String = "Voice Memo",
        val durationSec: Long = 0L,
        val isPaused: Boolean = false,
        val stopIntent: PendingIntent? = null,
        val pauseIntent: PendingIntent? = null,
        val packageName: String = "",
        val contentIntent: PendingIntent? = null,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class Stopwatch(
        override val id: String = "stopwatch",
        val label: String = "Stopwatch",
        val elapsedMs: Long = 0L,
        val isRunning: Boolean = true,
        val laps: List<Long> = emptyList(),
        val packageName: String = "",
        val contentIntent: PendingIntent? = null,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class Cast(
        override val id: String = "cast",
        val deviceName: String = "Smart TV",
        val appName: String = "Screen Cast",
        val isMiracast: Boolean = false,
        val packageName: String = "",
        val contentIntent: PendingIntent? = null,
        override val isSimulated: Boolean = false
    ) : IslandActivity

    data class SystemIndicator(
        override val id: String = "indicator",
        val type: IndicatorType,
        val title: String,
        val subtitle: String? = null,
        val progress: Float? = null,
        val batteryPercent: Int? = null,
        val accentColorArgb: Long = 0xFF30D158,
        val timestampMs: Long = System.currentTimeMillis()
    ) : IslandActivity
}

data class PrivacyStatus(
    val isMicActive: Boolean = false,
    val isCameraActive: Boolean = false
)

data class IslandUiState(
    val presentationMode: IslandPresentationMode = IslandPresentationMode.IDLE,
    val primaryActivity: IslandActivity? = null,
    val secondaryActivity: IslandActivity? = null,
    val privacyStatus: PrivacyStatus = PrivacyStatus(),
    val settings: IslandSettings = IslandSettings(),
    val isSettingsLoaded: Boolean = false,
    val isOverlayRunning: Boolean = false,
    val isAccessibilityRunning: Boolean = false,
    val isLandscape: Boolean = false,
    val isFullscreenApp: Boolean = false,
    val isDeviceLocked: Boolean = false,
    val isTorchActive: Boolean = false,
    val isHotspotActive: Boolean = false,
    val isDndActive: Boolean = false,
    val activeReplyAction: NotificationActionItem? = null,
    val activeActivities: List<IslandActivity> = emptyList(),
    val isAllEventsOpen: Boolean = false,
    val notificationQueue: List<IslandActivity.Notification> = emptyList(),
    val currentNotificationIndex: Int = 0,
    val notificationCycleDirection: Int = 1,
    val isCurrentNotificationPriority: Boolean = false,
    val observedAppPackages: Set<String> = emptySet()
)

data class PermissionSnapshot(
    val hasOverlayPermission: Boolean = false,
    val hasNotificationListener: Boolean = false,
    val hasAccessibilityService: Boolean = false,
    val hasPostNotifications: Boolean = false,
    val hasBluetoothConnect: Boolean = false,
    val hasPhoneState: Boolean = false,
    val isBatteryOptimizationIgnored: Boolean = false
) {
    val allCoreGranted: Boolean
        get() = hasOverlayPermission && hasNotificationListener && hasPostNotifications

    val grantedCount: Int
        get() = listOf(
            hasOverlayPermission,
            hasNotificationListener,
            hasAccessibilityService,
            hasPostNotifications,
            hasBluetoothConnect,
            hasPhoneState,
            isBatteryOptimizationIgnored
        ).count { it }

    val totalCount: Int = 7
}
