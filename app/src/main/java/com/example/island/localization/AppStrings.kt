package com.example.island.localization

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.island.model.AppLanguage

interface AppStrings {
    val language: AppLanguage

    // Bottom Nav / Rail
    val navHome: String
    val navTest: String
    val navSettings: String

    // Home Screen
    val appTitle: String
    val statusActiveLockscreen: String
    val statusActiveOverlay: String
    val statusOverlayPermissionNeeded: String
    val statusDisabled: String
    val interactivePreviewLabel: String
    val interactivePreviewHint: String
    val openTestLabButton: String
    val permissionsHeader: String
    val grantRuntimeBatchButton: String
    val permGrantedBadge: String
    val permGrantedContentDesc: String
    val permGrantAction: String
    val permAccessibilityTitle: String
    val permAccessibilityDesc: String
    val permOverlayTitle: String
    val permOverlayDesc: String
    val permNotifListenerTitle: String
    val permNotifListenerDesc: String
    val permPostNotifTitle: String
    val permPostNotifDesc: String
    val permBluetoothTitle: String
    val permBluetoothDesc: String
    val permPhoneTitle: String
    val permPhoneDesc: String
    val permBatteryTitle: String
    val permBatteryDesc: String

    // Customization Screen - Language Card
    val languageCardTitle: String
    val languageCardSubtitle: String
    val languageRussian: String
    val languageEnglish: String

    // Customization Screen - Geometry & Outline
    val geometryTitle: String
    val geometrySubtitle: String
    val geometryResetCenterContentDesc: String
    val geometryCenterButton: String
    val sliderOffsetX: String
    val sliderOffsetY: String
    val sliderWidth: String
    val sliderHeight: String
    val sliderCorner: String
    val themeManagerTitle: String
    val themeManagerSubtitle: String
    val sliderOpacity: String
    val bezelPresetsLabel: String
    val bezelPillLabel: String
    val bezelSoftCapsuleLabel: String
    val bezelSquircleLabel: String
    val bezelSmokedGlassLabel: String
    val themeResetContentDesc: String
    val unitDp: String
    val unitSeconds: String
    val unitPercent: String
    val switchEventOutlineTitle: String
    val switchEventOutlineSubtitle: String
    val sliderOutlineWidth: String
    val switchOutlineEventColorTitle: String
    val switchOutlineEventColorSubtitle: String
    val customOutlineColorLabel: String
    val selectedContentDesc: String

    // Customization Screen - Behavior & Gestures
    val behaviorTitle: String
    val switchHideIdleTitle: String
    val switchHideIdleSubtitle: String
    val switchHideLandscapeTitle: String
    val switchHideLandscapeSubtitle: String
    val switchHideFullscreenTitle: String
    val switchHideFullscreenSubtitle: String
    val switchLockScreenTitle: String
    val switchLockScreenSubtitle: String
    val switchSwapGesturesTitle: String
    val switchSwapGesturesSubtitle: String
    val sliderSpringiness: String
    val switchHapticsTitle: String
    val switchHapticsSubtitle: String

    // Customization Screen - Tracked Events
    val trackedEventsTitle: String
    val switchNotifTitle: String
    val switchNotifSubtitle: String
    val switchNotifAutoHideTitle: String
    val switchNotifAutoHideSubtitle: String
    val sliderNotifAutoHideDelay: String
    val switchNotifFullContentTitle: String
    val switchNotifFullContentSubtitle: String
    val switchMediaTitle: String
    val switchMediaSubtitle: String
    val switchCallsTitle: String
    val switchCallsSubtitle: String
    val switchSystemIndicatorsTitle: String
    val switchSystemIndicatorsSubtitle: String
    val switchPrivacyIndicatorsTitle: String
    val switchPrivacyIndicatorsSubtitle: String
    val switchUnlockAnimationTitle: String
    val switchUnlockAnimationSubtitle: String

    // Customization Screen - Per-Event Widths
    val eventWidthsTitle: String
    val eventWidthsSubtitle: String
    val resetButton: String
    val collapseContentDesc: String
    val expandContentDesc: String

    // Customization Screen - Filters & Quick Settings
    val filtersAndQsTitle: String
    val blacklistAndPriorityTitle: String
    val filterSummaryTemplate: (vip: Int, hidden: Int) -> String
    val chooseAppsContentDesc: String
    val configureButton: String
    val qsTileTitle: String
    val qsTileSubtitle: String
    val qsTileAddContentDesc: String
    val qsTileAddButton: String
    val qsTileToastAdded: String
    val qsTileToastPrompt: String
    val qsTileToastLegacy: String

    // App Filter Dialog
    val appFilterDialogTitle: String
    val appFilterDialogSubtitle: String
    val closeContentDesc: String
    val appFilterSearchPlaceholder: String
    val noAppsFound: String
    val filterModeNormal: String
    val filterModePriority: String
    val filterModeHide: String

    // Test Lab Screen
    val testLabTitle: String
    val testLabSubtitle: String
    val resetContentDesc: String
    val testMediaTitle: String
    val testMediaSubtitle: String
    val testNotifTitle: String
    val testNotifSubtitle: String
    val testCallTitle: String
    val testCallSubtitle: String
    val testSplitTitle: String
    val testSplitSubtitle: String
    val testNavTitle: String
    val testNavSubtitle: String
    val testTorchTitle: String
    val testTorchSubtitle: String
    val testHotspotTitle: String
    val testHotspotSubtitle: String
    val testDndTitle: String
    val testDndSubtitle: String
    val testDownloadTitle: String
    val testDownloadSubtitle: String
    val testHeadphonesTitle: String
    val testHeadphonesSubtitle: String
    val testTimerTitle: String
    val testTimerSubtitle: String
    val testChargingTitle: String
    val testChargingSubtitle: String
    val testScreenRecTitle: String
    val testScreenRecSubtitle: String
    val testVoiceMemoTitle: String
    val testVoiceMemoSubtitle: String
    val testBtOnTitle: String
    val testBtOnSubtitle: String
    val testAlarmTitle: String
    val testAlarmSubtitle: String
    val testFindMyTitle: String
    val testFindMySubtitle: String
    val testLowBatteryTitle: String
    val testLowBatterySubtitle: String
    val testSilentTitleSilent: String
    val testSilentTitleRing: String
    val testSilentSubtitle: String
    val testAirplaneTitle: String
    val testAirplaneSubtitle: String
    val testPrivacyTitle: String
    val testPrivacySubtitle: String
    val testFaceIdTitle: String
    val testFaceIdSubtitle: String
    val testNotifStackTitle: String
    val testNotifStackSubtitle: String
    val testStopwatchTitle: String
    val testStopwatchSubtitle: String
    val testVpnTitle: String
    val testVpnSubtitle: String
    val testWifiTitle: String
    val testWifiSubtitle: String
    val testBatterySaverTitle: String
    val testBatterySaverSubtitle: String
    val testCastTitle: String
    val testCastSubtitle: String
    val testQuickShareTitle: String
    val testQuickShareSubtitle: String

    // All Events Overlay
    val allEventsTitle: String
    val allEventsEmptyHint: String
    val allEventsActiveHint: (count: Int) -> String
    val closeEventsContentDesc: String
    val noActiveEventsBody: String
    val badgeOnIsland: String
    val badgeInBubble: String
    val dismissEventContentDesc: String
    val mediaPlaying: String
    val mediaPaused: String
    val newNotificationFallback: String
    val stackBadge: (count: Int) -> String
    val incomingCall: String
    val outgoingCall: String
    val activeCallDuration: (time: String) -> String
    val timerRemaining: (time: String) -> String
    val stopwatchRunning: String
    val stopwatchPaused: String
    val castTarget: (device: String) -> String
    val torchTitle: String
    val torchBrightness: (lvl: Int, max: Int) -> String
    val torchOn: String
    val screenRecordingTitle: String
    val recordingDuration: (time: String) -> String
    val voiceMemoDuration: (time: String) -> String
    val systemStatusFallback: String

    // Dynamic Island Overlay
    val priorityChipLabel: String
    val stopwatchLapLabel: (lapNumber: Int, formatted: String) -> String
    val castDisconnectButton: String
    val nowLabel: String
    val expandNotificationContentDesc: String
    val indicatorOn: String
    val indicatorOff: String
    val indicatorLowBattery: String
    val indicatorConnected: String
    val indicatorAirplane: String
    val indicatorHotspot: String
    val indicatorRecordingSaved: String
    val indicatorFindMy: String
    val indicatorVpnActive: String
    val indicatorVpnOff: String
    val indicatorBatterySaver: String
    val indicatorSaverOff: String
    val indicatorCastOff: String
    val navOpenMapsButton: String
    val hideButton: String
    val stopScreenRecContentDesc: String
    val stopVoiceMemoContentDesc: String
    val prevTrackContentDesc: String
    val nextTrackContentDesc: String
    val pauseContentDesc: String
    val playContentDesc: String
    val resumeContentDesc: String
    val inlineReplyPlaceholder: String
    val sendReplyContentDesc: String
    val cancelReplyContentDesc: String
    val openButton: String
    val dismissButton: String
    val declineCallContentDesc: String
    val acceptCallContentDesc: String
    val muteMicContentDesc: String
    val unmuteMicContentDesc: String
    val cancelTimerContentDesc: String
    val torchOnContentDesc: String
    val stopwatchLapContentDesc: String
    val stopwatchResetContentDesc: String
    val torchPillContentDesc: String
    val activityPillContentDesc: String

    companion object {
        fun forLanguage(language: AppLanguage): AppStrings {
            return when (language) {
                AppLanguage.RU -> RussianStrings
                AppLanguage.EN -> EnglishStrings
            }
        }
    }
}

object RussianStrings : AppStrings {
    override val language = AppLanguage.RU
    override val navHome = "Главная"
    override val navTest = "Тест"
    override val navSettings = "Настройка"

    override val appTitle = "Dynamic Island"
    override val statusActiveLockscreen = "Активен • Локскрин и все окна"
    override val statusActiveOverlay = "Активен поверх всех окон"
    override val statusOverlayPermissionNeeded = "Требуется разрешение наложения"
    override val statusDisabled = "Островок выключен"
    override val interactivePreviewLabel = "ИНТЕРАКТИВНОЕ ПРЕВЬЮ"
    override val interactivePreviewHint = "Тап/удержание — раскрыть • Свайп вбок — скрыть"
    override val openTestLabButton = "Открыть панель теста всех режимов"
    override val permissionsHeader = "Разрешения и доступ"
    override val grantRuntimeBatchButton = "Запросить системные разрешения разом"
    override val permGrantedBadge = "Готово"
    override val permGrantedContentDesc = "Выдано"
    override val permGrantAction = "Выдать"
    override val permAccessibilityTitle = "Специальные возможности"
    override val permAccessibilityDesc = "Показ поверх экрана блокировки и шторки, отслеживание таймеров и системных событий"
    override val permOverlayTitle = "Поверх других окон"
    override val permOverlayDesc = "Позволяет отображать Dynamic Island поверх рабочего стола и всех приложений"
    override val permNotifListenerTitle = "Доступ к уведомлениям"
    override val permNotifListenerDesc = "Уведомления с кнопками ответа, прогресс загрузок и реальный медиаплеер"
    override val permPostNotifTitle = "Уведомления службы"
    override val permPostNotifDesc = "Поддерживает стабильную работу фонового сервиса на Android 13 и выше"
    override val permBluetoothTitle = "Bluetooth-устройства"
    override val permBluetoothDesc = "Определяет подключение AirPods и беспроводных наушников с уровнем заряда"
    override val permPhoneTitle = "Состояние вызовов"
    override val permPhoneDesc = "Отображает входящие звонки, длительность разговора и быстрые кнопки"
    override val permBatteryTitle = "Фоновый режим без ограничений"
    override val permBatteryDesc = "Защищает островок от закрытия системой при экономии заряда батареи"

    override val languageCardTitle = "Язык интерфейса"
    override val languageCardSubtitle = "Мгновенное переключение языка меню, тестов и оверлея"
    override val languageRussian = "Русский"
    override val languageEnglish = "English"

    override val geometryTitle = "Позиция и размеры"
    override val geometrySubtitle = "Точная подгонка под фронтальную камеру"
    override val geometryResetCenterContentDesc = "Сбросить по центру"
    override val geometryCenterButton = "Центр"
    override val sliderOffsetX = "Смещение по горизонтали (X)"
    override val sliderOffsetY = "Отступ сверху (Y)"
    override val sliderWidth = "Ширина островка"
    override val sliderHeight = "Высота островка"
    override val sliderCorner = "Скругление углов"
    override val themeManagerTitle = "Менеджер тем и рамок"
    override val themeManagerSubtitle = "Скругление и прозрачность островка под форму экрана и выреза"
    override val sliderOpacity = "Прозрачность фона"
    override val bezelPresetsLabel = "Стили корпуса и рамок"
    override val bezelPillLabel = "Пилюля OLED"
    override val bezelSoftCapsuleLabel = "Мягкая капсула"
    override val bezelSquircleLabel = "Сквиркл"
    override val bezelSmokedGlassLabel = "Дымчатое стекло"
    override val themeResetContentDesc = "Сбросить тему"
    override val unitDp = "dp"
    override val unitSeconds = "с"
    override val unitPercent = "%"
    override val switchEventOutlineTitle = "Цветной аутлайн события"
    override val switchEventOutlineSubtitle = "Подсвечивать край островка цветом активного события"
    override val sliderOutlineWidth = "Ширина аутлайна"
    override val switchOutlineEventColorTitle = "Цвет аутлайна по событию"
    override val switchOutlineEventColorSubtitle = "Если выключено — используется цвет, выбранный вручную"
    override val customOutlineColorLabel = "Цвет аутлайна вручную"
    override val selectedContentDesc = "Выбрано"

    override val behaviorTitle = "Поведение и жесты"
    override val switchHideIdleTitle = "Скрывать в режиме ожидания"
    override val switchHideIdleSubtitle = "Убирает пилюлю с экрана, когда нет активных событий"
    override val switchHideLandscapeTitle = "Скрывать в альбомном режиме"
    override val switchHideLandscapeSubtitle = "Убирает островок при горизонтальной ориентации экрана"
    override val switchHideFullscreenTitle = "Скрывать в полноэкранных играх и видео"
    override val switchHideFullscreenSubtitle = "Автоматически прячется, когда активное приложение скрывает статус-бар"
    override val switchLockScreenTitle = "Показывать на экране блокировки"
    override val switchLockScreenSubtitle = "Отображает плеер, таймер и вызовы поверх локскрина"
    override val switchSwapGesturesTitle = "Менять тап и удержание местами"
    override val switchSwapGesturesSubtitle = "Удержание открывает приложение, короткий тап раскрывает карточку"
    override val sliderSpringiness = "Пружинность анимаций"
    override val switchHapticsTitle = "Тактильный отклик (вибрация)"
    override val switchHapticsSubtitle = "Лёгкий импульс при касании и раскрытии Dynamic Island"

    override val trackedEventsTitle = "Отслеживаемые события"
    override val switchNotifTitle = "Уведомления приложений"
    override val switchNotifSubtitle = "Всплывающие баннеры и быстрое открытие"
    override val switchNotifAutoHideTitle = "Автоскрытие уведомлений"
    override val switchNotifAutoHideSubtitle = "Автоматически скрывать всплывающее и раскрытое уведомление; если выключено — остаётся до свайпа"
    override val sliderNotifAutoHideDelay = "Задержка автоскрытия"
    override val switchNotifFullContentTitle = "Полное содержимое уведомления"
    override val switchNotifFullContentSubtitle = "Показывать заголовок и текст; если выключено — только иконку и название приложения"
    override val switchMediaTitle = "Медиаплеер и эквалайзер"
    override val switchMediaSubtitle = "Живая спектральная волна, обложка и управление треком"
    override val switchCallsTitle = "Звонки"
    override val switchCallsSubtitle = "Отображение входящих вызовов и таймера разговора"
    override val switchSystemIndicatorsTitle = "Системные индикаторы"
    override val switchSystemIndicatorsSubtitle = "Зарядка, Bluetooth-наушники, фонарик и режимы"
    override val switchPrivacyIndicatorsTitle = "Индикаторы камеры и микрофона"
    override val switchPrivacyIndicatorsSubtitle = "Зелёная и оранжевая точки приватности как в iOS"
    override val switchUnlockAnimationTitle = "Анимация разблокировки экрана"
    override val switchUnlockAnimationSubtitle = "Иконка замка при снятии блокировки"

    override val eventWidthsTitle = "Ширина разворота событий"
    override val eventWidthsSubtitle = "Отдельная ширина по горизонтали для каждого события"
    override val resetButton = "Сброс"
    override val collapseContentDesc = "Свернуть"
    override val expandContentDesc = "Развернуть"

    override val filtersAndQsTitle = "Фильтры и быстрые настройки"
    override val blacklistAndPriorityTitle = "Чёрный список и приоритеты"
    override val filterSummaryTemplate: (vip: Int, hidden: Int) -> String = { vip, hidden -> "VIP: $vip • Скрыто: $hidden" }
    override val chooseAppsContentDesc = "Выбрать приложения"
    override val configureButton = "Настроить"
    override val qsTileTitle = "Плитка в шторке Android"
    override val qsTileSubtitle = "Включайте и отключайте островок в одно нажатие из быстрых настроек"
    override val qsTileAddContentDesc = "Добавить плитку в шторку"
    override val qsTileAddButton = "В шторку"
    override val qsTileToastAdded = "Плитка Dynamic Island добавлена в шторку"
    override val qsTileToastPrompt = "Вы можете добавить плитку через карандаш в шторке Android"
    override val qsTileToastLegacy = "Откройте шторку Android и нажмите «Изменить», чтобы добавить плитку Dynamic Island"

    override val appFilterDialogTitle = "Фильтры приложений"
    override val appFilterDialogSubtitle = "Приоритет поднимает уведомление наверх • Скрыть блокирует"
    override val closeContentDesc = "Закрыть"
    override val appFilterSearchPlaceholder = "Поиск по названию или пакету"
    override val noAppsFound = "Приложения не найдены"
    override val filterModeNormal = "Обычный"
    override val filterModePriority = "Приоритет"
    override val filterModeHide = "Скрывать"

    override val testLabTitle = "Лаборатория режимов"
    override val testLabSubtitle = "Свайп вбок — скрыть • Кружок влево/вниз — обмен и список"
    override val resetContentDesc = "Сбросить"
    override val testMediaTitle = "Медиаплеер"
    override val testMediaSubtitle = "Волна, обложка, перемотка"
    override val testNotifTitle = "Уведомление + ответ"
    override val testNotifSubtitle = "Кнопки действий и быстрый ввод"
    override val testCallTitle = "Входящий звонок"
    override val testCallSubtitle = "Кнопки Принять и Сброс"
    override val testSplitTitle = "Двойной режим"
    override val testSplitSubtitle = "Музыка + пузырёк таймера"
    override val testNavTitle = "Навигация (Карты)"
    override val testNavSubtitle = "Google и Яндекс Карты: повороты"
    override val testTorchTitle = "Фонарик (Яркость)"
    override val testTorchSubtitle = "Регулировка силы и выключение"
    override val testHotspotTitle = "Точка доступа"
    override val testHotspotSubtitle = "Индикатор раздачи Wi-Fi"
    override val testDndTitle = "Не беспокоить"
    override val testDndSubtitle = "Режим тишины с луной iOS"
    override val testDownloadTitle = "Загрузка файла"
    override val testDownloadSubtitle = "Кольцо и шкала прогресса"
    override val testHeadphonesTitle = "AirPods / BT"
    override val testHeadphonesSubtitle = "Подключение и заряд 94%"
    override val testTimerTitle = "Таймер 01:30"
    override val testTimerSubtitle = "Живой обратный отсчёт"
    override val testChargingTitle = "Зарядка 82%"
    override val testChargingSubtitle = "Горизонтальный индикатор заряда"
    override val testScreenRecTitle = "Запись экрана"
    override val testScreenRecSubtitle = "Живой таймер и кнопка стоп"
    override val testVoiceMemoTitle = "Диктофон"
    override val testVoiceMemoSubtitle = "Волна записи и сохранение"
    override val testBtOnTitle = "Bluetooth вкл."
    override val testBtOnSubtitle = "Анимация включения Bluetooth"
    override val testAlarmTitle = "Будильник (2с)"
    override val testAlarmSubtitle = "Появляется на 2 секунды"
    override val testFindMyTitle = "Поиск устройства"
    override val testFindMySubtitle = "Радар Find My iPhone"
    override val testLowBatteryTitle = "Низкий заряд"
    override val testLowBatterySubtitle = "Предупреждение 15%"
    override val testSilentTitleSilent = "Без звука"
    override val testSilentTitleRing = "Звук вкл."
    override val testSilentSubtitle = "Анимация колокольчика"
    override val testAirplaneTitle = "Режим полёта"
    override val testAirplaneSubtitle = "Оранжевый самолёт iOS"
    override val testPrivacyTitle = "Камера и микрофон"
    override val testPrivacySubtitle = "Точки приватности iOS"
    override val testFaceIdTitle = "Разблокировка"
    override val testFaceIdSubtitle = "Пружинная анимация замка"
    override val testNotifStackTitle = "Стек уведомлений (3)"
    override val testNotifStackSubtitle = "Свайп влево — пролистнуть • Вправо — скрыть"
    override val testStopwatchTitle = "Секундомер"
    override val testStopwatchSubtitle = "Вспышка 2.5с + компактный хронометр"
    override val testVpnTitle = "VPN статус"
    override val testVpnSubtitle = "Щит с отрисовкой и замком (2.5с)"
    override val testWifiTitle = "Wi-Fi / Сеть"
    override val testWifiSubtitle = "Волна по дугам от шарика (2.5с)"
    override val testBatterySaverTitle = "Энергосбережение"
    override val testBatterySaverSubtitle = "Батарея + знак Battery Saver (2.5с)"
    override val testCastTitle = "Трансляция экрана"
    override val testCastSubtitle = "Вспышка 2.5с + компактный Cast"
    override val testQuickShareTitle = "Quick Share"
    override val testQuickShareSubtitle = "Встречные стрелки передачи (2.8с)"

    override val allEventsTitle = "Все события"
    override val allEventsEmptyHint = "Нет активных событий"
    override val allEventsActiveHint: (count: Int) -> String = { count -> "Активно: $count • Нажмите для вывода на остров" }
    override val closeEventsContentDesc = "Закрыть список событий"
    override val noActiveEventsBody = "Сейчас нет активных событий"
    override val badgeOnIsland = "На острове"
    override val badgeInBubble = "В кружке"
    override val dismissEventContentDesc = "Убрать событие"
    override val mediaPlaying = "Играет"
    override val mediaPaused = "Пауза"
    override val newNotificationFallback = "Новое уведомление"
    override val stackBadge: (count: Int) -> String = { count -> "Стек $count" }
    override val incomingCall = "Входящий звонок"
    override val outgoingCall = "Вызов..."
    override val activeCallDuration: (time: String) -> String = { time -> "Разговор $time" }
    override val timerRemaining: (time: String) -> String = { time -> "Осталось $time" }
    override val stopwatchRunning = "Идёт"
    override val stopwatchPaused = "Пауза"
    override val castTarget: (device: String) -> String = { device -> "Экран: $device" }
    override val torchTitle = "Фонарик"
    override val torchBrightness: (lvl: Int, max: Int) -> String = { lvl, max -> "Яркость $lvl/$max" }
    override val torchOn = "Включён"
    override val screenRecordingTitle = "Запись экрана"
    override val recordingDuration: (time: String) -> String = { time -> "Длительность $time" }
    override val voiceMemoDuration: (time: String) -> String = { time -> "Запись $time" }
    override val systemStatusFallback = "Системный статус"

    override val priorityChipLabel = "Важное"
    override val stopwatchLapLabel: (lapNumber: Int, formatted: String) -> String = { lapNumber, formatted -> "Круг $lapNumber: $formatted" }
    override val castDisconnectButton = "Отключить"
    override val nowLabel = "сейчас"
    override val expandNotificationContentDesc = "Развернуть уведомление"
    override val indicatorOn = "Вкл"
    override val indicatorOff = "Выкл"
    override val indicatorLowBattery = "Низкий заряд"
    override val indicatorConnected = "Подключено"
    override val indicatorAirplane = "В самолёте"
    override val indicatorHotspot = "Модем"
    override val indicatorRecordingSaved = "Запись сохранена"
    override val indicatorFindMy = "Поиск"
    override val indicatorVpnActive = "VPN вкл"
    override val indicatorVpnOff = "VPN выкл"
    override val indicatorBatterySaver = "Экономия вкл"
    override val indicatorSaverOff = "Экономия выкл"
    override val indicatorCastOff = "Cast выкл"
    override val navOpenMapsButton = "Открыть карты"
    override val hideButton = "Скрыть"
    override val stopScreenRecContentDesc = "Остановить запись экрана"
    override val stopVoiceMemoContentDesc = "Остановить диктофон"
    override val prevTrackContentDesc = "Предыдущий трек"
    override val nextTrackContentDesc = "Следующий трек"
    override val pauseContentDesc = "Пауза"
    override val playContentDesc = "Воспроизвести"
    override val resumeContentDesc = "Продолжить"
    override val inlineReplyPlaceholder = "Написать ответ..."
    override val sendReplyContentDesc = "Отправить ответ"
    override val cancelReplyContentDesc = "Отменить ответ"
    override val openButton = "Открыть"
    override val dismissButton = "Скрыть"
    override val declineCallContentDesc = "Сбросить"
    override val acceptCallContentDesc = "Принять"
    override val muteMicContentDesc = "Выключить микрофон"
    override val unmuteMicContentDesc = "Включить микрофон"
    override val cancelTimerContentDesc = "Отменить таймер"
    override val torchOnContentDesc = "Фонарик включён"
    override val stopwatchLapContentDesc = "Круг"
    override val stopwatchResetContentDesc = "Сбросить"
    override val torchPillContentDesc = "Фонарик"
    override val activityPillContentDesc = "Активность"
}

object EnglishStrings : AppStrings {
    override val language = AppLanguage.EN
    override val navHome = "Home"
    override val navTest = "Test Lab"
    override val navSettings = "Customize"

    override val appTitle = "Dynamic Island"
    override val statusActiveLockscreen = "Active • Lock screen & all windows"
    override val statusActiveOverlay = "Active over all windows"
    override val statusOverlayPermissionNeeded = "Overlay permission required"
    override val statusDisabled = "Island is disabled"
    override val interactivePreviewLabel = "INTERACTIVE PREVIEW"
    override val interactivePreviewHint = "Tap / Hold to expand • Swipe sideways to hide"
    override val openTestLabButton = "Open Live Test Lab"
    override val permissionsHeader = "Permissions & Access"
    override val grantRuntimeBatchButton = "Grant runtime permissions at once"
    override val permGrantedBadge = "Ready"
    override val permGrantedContentDesc = "Granted"
    override val permGrantAction = "Allow"
    override val permAccessibilityTitle = "Accessibility Service"
    override val permAccessibilityDesc = "Display over lock screen and shade, detect timers and system events"
    override val permOverlayTitle = "Display Over Other Apps"
    override val permOverlayDesc = "Allows showing Dynamic Island above home screen and all apps"
    override val permNotifListenerTitle = "Notification Access"
    override val permNotifListenerDesc = "Notifications with inline reply, download progress, and live media controls"
    override val permPostNotifTitle = "Service Notifications"
    override val permPostNotifDesc = "Keeps the background overlay service running reliably on Android 13+"
    override val permBluetoothTitle = "Bluetooth Devices"
    override val permBluetoothDesc = "Detects AirPods and wireless headphones with live battery level"
    override val permPhoneTitle = "Phone Call State"
    override val permPhoneDesc = "Shows incoming calls, call duration timer, and quick answer buttons"
    override val permBatteryTitle = "Unrestricted Background Mode"
    override val permBatteryDesc = "Prevents the system from killing the island under battery optimization"

    override val languageCardTitle = "App Language"
    override val languageCardSubtitle = "Instant switch for UI menus, test scenarios, and overlay"
    override val languageRussian = "Русский"
    override val languageEnglish = "English"

    override val geometryTitle = "Position & Size"
    override val geometrySubtitle = "Precision alignment around the front camera cutout"
    override val geometryResetCenterContentDesc = "Reset to center"
    override val geometryCenterButton = "Center"
    override val sliderOffsetX = "Horizontal offset (X)"
    override val sliderOffsetY = "Top offset (Y)"
    override val sliderWidth = "Island width"
    override val sliderHeight = "Island height"
    override val sliderCorner = "Corner radius"
    override val themeManagerTitle = "Theme & Bezel Manager"
    override val themeManagerSubtitle = "Customize corner radius and background opacity to match device bezels"
    override val sliderOpacity = "Background opacity"
    override val bezelPresetsLabel = "Device bezel styles"
    override val bezelPillLabel = "OLED Pill"
    override val bezelSoftCapsuleLabel = "Soft Capsule"
    override val bezelSquircleLabel = "Squircle"
    override val bezelSmokedGlassLabel = "Smoked Glass"
    override val themeResetContentDesc = "Reset theme"
    override val unitDp = "dp"
    override val unitSeconds = "s"
    override val unitPercent = "%"
    override val switchEventOutlineTitle = "Colored event outline"
    override val switchEventOutlineSubtitle = "Highlight the island border with the active event accent color"
    override val sliderOutlineWidth = "Outline thickness"
    override val switchOutlineEventColorTitle = "Match outline to event color"
    override val switchOutlineEventColorSubtitle = "When disabled, uses your manually selected border color"
    override val customOutlineColorLabel = "Custom outline color"
    override val selectedContentDesc = "Selected"

    override val behaviorTitle = "Behavior & Gestures"
    override val switchHideIdleTitle = "Hide when idle"
    override val switchHideIdleSubtitle = "Hides the pill from the screen when no activities are active"
    override val switchHideLandscapeTitle = "Hide in landscape mode"
    override val switchHideLandscapeSubtitle = "Automatically hides the island during horizontal orientation"
    override val switchHideFullscreenTitle = "Hide in fullscreen games & video"
    override val switchHideFullscreenSubtitle = "Automatically hides when the active app hides the status bar"
    override val switchLockScreenTitle = "Show on lock screen"
    override val switchLockScreenSubtitle = "Displays media player, timers, and calls over the lock screen"
    override val switchSwapGesturesTitle = "Swap tap and long-press"
    override val switchSwapGesturesSubtitle = "Long-press opens the app, short tap expands the island card"
    override val sliderSpringiness = "Animation springiness"
    override val switchHapticsTitle = "Haptic feedback"
    override val switchHapticsSubtitle = "Subtle vibration pulse when tapping and expanding Dynamic Island"

    override val trackedEventsTitle = "Tracked Events"
    override val switchNotifTitle = "App notifications"
    override val switchNotifSubtitle = "Floating toast banners and quick open actions"
    override val switchNotifAutoHideTitle = "Auto-hide notifications"
    override val switchNotifAutoHideSubtitle = "Automatically dismiss banners after timeout; if off, stays until swiped"
    override val sliderNotifAutoHideDelay = "Auto-hide delay"
    override val switchNotifFullContentTitle = "Full notification content"
    override val switchNotifFullContentSubtitle = "Show title and message body; if off, shows only app icon and name"
    override val switchMediaTitle = "Media player & visualizer"
    override val switchMediaSubtitle = "Live spectral waveform, album art, and playback controls"
    override val switchCallsTitle = "Phone calls"
    override val switchCallsSubtitle = "Displays incoming call banners and live call timer"
    override val switchSystemIndicatorsTitle = "System indicators"
    override val switchSystemIndicatorsSubtitle = "Charging, Bluetooth headphones, flashlight, and toggles"
    override val switchPrivacyIndicatorsTitle = "Camera & mic privacy dots"
    override val switchPrivacyIndicatorsSubtitle = "iOS-style green and orange privacy dots"
    override val switchUnlockAnimationTitle = "Unlock padlock animation"
    override val switchUnlockAnimationSubtitle = "Animated lock icon when unlocking the screen"

    override val eventWidthsTitle = "Per-Event Island Width"
    override val eventWidthsSubtitle = "Individual horizontal width for each event type"
    override val resetButton = "Reset"
    override val collapseContentDesc = "Collapse"
    override val expandContentDesc = "Expand"

    override val filtersAndQsTitle = "App Filters & Quick Settings"
    override val blacklistAndPriorityTitle = "Blacklist & Priority Apps"
    override val filterSummaryTemplate: (vip: Int, hidden: Int) -> String = { vip, hidden -> "VIP: $vip • Hidden: $hidden" }
    override val chooseAppsContentDesc = "Choose apps"
    override val configureButton = "Configure"
    override val qsTileTitle = "Quick Settings Tile"
    override val qsTileSubtitle = "Toggle Dynamic Island on or off in one tap from the system shade"
    override val qsTileAddContentDesc = "Add Quick Settings tile"
    override val qsTileAddButton = "Add Tile"
    override val qsTileToastAdded = "Dynamic Island tile added to Quick Settings"
    override val qsTileToastPrompt = "You can add the tile using the Edit pencil in Quick Settings"
    override val qsTileToastLegacy = "Open Quick Settings and tap Edit to add the Dynamic Island tile"

    override val appFilterDialogTitle = "App Filters"
    override val appFilterDialogSubtitle = "Priority pins notifications to top • Hide blocks them"
    override val closeContentDesc = "Close"
    override val appFilterSearchPlaceholder = "Search by app name or package"
    override val noAppsFound = "No apps found"
    override val filterModeNormal = "Normal"
    override val filterModePriority = "Priority"
    override val filterModeHide = "Hide"

    override val testLabTitle = "Test Lab"
    override val testLabSubtitle = "Swipe sideways to dismiss • Drag bubble left/down to swap & view list"
    override val resetContentDesc = "Reset"
    override val testMediaTitle = "Media Player"
    override val testMediaSubtitle = "Waveform, artwork, and scrubber"
    override val testNotifTitle = "Notification + Reply"
    override val testNotifSubtitle = "Action buttons and inline quick reply"
    override val testCallTitle = "Incoming Call"
    override val testCallSubtitle = "Accept and Decline controls"
    override val testSplitTitle = "Split Dual Mode"
    override val testSplitSubtitle = "Music + detached timer bubble"
    override val testNavTitle = "Navigation (Maps)"
    override val testNavSubtitle = "Google & Yandex Maps turn prompts"
    override val testTorchTitle = "Flashlight (Strength)"
    override val testTorchSubtitle = "Brightness slider and quick toggle"
    override val testHotspotTitle = "Hotspot"
    override val testHotspotSubtitle = "Wi-Fi tethering status indicator"
    override val testDndTitle = "Do Not Disturb"
    override val testDndSubtitle = "iOS-style moon focus indicator"
    override val testDownloadTitle = "File Download"
    override val testDownloadSubtitle = "Progress ring and bar"
    override val testHeadphonesTitle = "AirPods / BT"
    override val testHeadphonesSubtitle = "Connection and 94% battery ring"
    override val testTimerTitle = "Timer 01:30"
    override val testTimerSubtitle = "Live countdown ring"
    override val testChargingTitle = "Charging 82%"
    override val testChargingSubtitle = "Horizontal battery capsule"
    override val testScreenRecTitle = "Screen Recording"
    override val testScreenRecSubtitle = "Live timer and stop button"
    override val testVoiceMemoTitle = "Voice Memo"
    override val testVoiceMemoSubtitle = "Recording wave and saved toast"
    override val testBtOnTitle = "Bluetooth On"
    override val testBtOnSubtitle = "Bluetooth toggle animation"
    override val testAlarmTitle = "Alarm (2s)"
    override val testAlarmSubtitle = "2-second scheduled alarm banner"
    override val testFindMyTitle = "Find My Device"
    override val testFindMySubtitle = "Find My radar pulse"
    override val testLowBatteryTitle = "Low Battery"
    override val testLowBatterySubtitle = "15% battery warning capsule"
    override val testSilentTitleSilent = "Silent Mode"
    override val testSilentTitleRing = "Ring Mode"
    override val testSilentSubtitle = "Bell ringer toggle animation"
    override val testAirplaneTitle = "Airplane Mode"
    override val testAirplaneSubtitle = "Amber iOS airplane indicator"
    override val testPrivacyTitle = "Camera & Mic"
    override val testPrivacySubtitle = "iOS privacy sensor dots"
    override val testFaceIdTitle = "Screen Unlock"
    override val testFaceIdSubtitle = "Springy padlock animation"
    override val testNotifStackTitle = "Notification Stack (3)"
    override val testNotifStackSubtitle = "Swipe left to flip • Swipe right to dismiss"
    override val testStopwatchTitle = "Stopwatch"
    override val testStopwatchSubtitle = "2.5s flash + compact chronometer"
    override val testVpnTitle = "VPN Status"
    override val testVpnSubtitle = "Animated shield & lock (2.5s)"
    override val testWifiTitle = "Wi-Fi / Network"
    override val testWifiSubtitle = "Radiating wave arcs (2.5s)"
    override val testBatterySaverTitle = "Battery Saver"
    override val testBatterySaverSubtitle = "Battery capsule + leaf badge (2.5s)"
    override val testCastTitle = "Screen Cast"
    override val testCastSubtitle = "2.5s flash + compact Cast pill"
    override val testQuickShareTitle = "Quick Share"
    override val testQuickShareSubtitle = "Transfer arrows animation (2.8s)"

    override val allEventsTitle = "All Events"
    override val allEventsEmptyHint = "No active events"
    override val allEventsActiveHint: (count: Int) -> String = { count -> "Active: $count • Tap to focus on Island" }
    override val closeEventsContentDesc = "Close events list"
    override val noActiveEventsBody = "No active events right now"
    override val badgeOnIsland = "On Island"
    override val badgeInBubble = "In Bubble"
    override val dismissEventContentDesc = "Dismiss event"
    override val mediaPlaying = "Playing"
    override val mediaPaused = "Paused"
    override val newNotificationFallback = "New notification"
    override val stackBadge: (count: Int) -> String = { count -> "Stack $count" }
    override val incomingCall = "Incoming call"
    override val outgoingCall = "Calling..."
    override val activeCallDuration: (time: String) -> String = { time -> "Call $time" }
    override val timerRemaining: (time: String) -> String = { time -> "$time left" }
    override val stopwatchRunning = "Running"
    override val stopwatchPaused = "Paused"
    override val castTarget: (device: String) -> String = { device -> "Screen: $device" }
    override val torchTitle = "Flashlight"
    override val torchBrightness: (lvl: Int, max: Int) -> String = { lvl, max -> "Brightness $lvl/$max" }
    override val torchOn = "On"
    override val screenRecordingTitle = "Screen Recording"
    override val recordingDuration: (time: String) -> String = { time -> "Duration $time" }
    override val voiceMemoDuration: (time: String) -> String = { time -> "Recorded $time" }
    override val systemStatusFallback = "System status"

    override val priorityChipLabel = "VIP"
    override val stopwatchLapLabel: (lapNumber: Int, formatted: String) -> String = { lapNumber, formatted -> "Lap $lapNumber: $formatted" }
    override val castDisconnectButton = "Disconnect"
    override val nowLabel = "now"
    override val expandNotificationContentDesc = "Expand notification"
    override val indicatorOn = "On"
    override val indicatorOff = "Off"
    override val indicatorLowBattery = "Low Battery"
    override val indicatorConnected = "Connected"
    override val indicatorAirplane = "Airplane"
    override val indicatorHotspot = "Hotspot"
    override val indicatorRecordingSaved = "Recording saved"
    override val indicatorFindMy = "Find My"
    override val indicatorVpnActive = "VPN Active"
    override val indicatorVpnOff = "VPN Off"
    override val indicatorBatterySaver = "Battery Saver"
    override val indicatorSaverOff = "Saver Off"
    override val indicatorCastOff = "Cast Off"
    override val navOpenMapsButton = "Open Maps"
    override val hideButton = "Hide"
    override val stopScreenRecContentDesc = "Stop Screen Recording"
    override val stopVoiceMemoContentDesc = "Stop Voice Memo"
    override val prevTrackContentDesc = "Previous track"
    override val nextTrackContentDesc = "Next track"
    override val pauseContentDesc = "Pause"
    override val playContentDesc = "Play"
    override val resumeContentDesc = "Resume"
    override val inlineReplyPlaceholder = "Type reply..."
    override val sendReplyContentDesc = "Send reply"
    override val cancelReplyContentDesc = "Cancel reply"
    override val openButton = "Open"
    override val dismissButton = "Dismiss"
    override val declineCallContentDesc = "Decline"
    override val acceptCallContentDesc = "Accept"
    override val muteMicContentDesc = "Mute microphone"
    override val unmuteMicContentDesc = "Unmute microphone"
    override val cancelTimerContentDesc = "Cancel timer"
    override val torchOnContentDesc = "Torch On"
    override val stopwatchLapContentDesc = "Lap"
    override val stopwatchResetContentDesc = "Reset"
    override val torchPillContentDesc = "Torch"
    override val activityPillContentDesc = "Activity"
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { RussianStrings }
