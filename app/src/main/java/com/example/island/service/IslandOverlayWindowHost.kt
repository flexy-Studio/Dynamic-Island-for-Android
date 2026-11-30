package com.example.island.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.island.engine.IslandStateEngine
import com.example.island.localization.AppStrings
import com.example.island.localization.LocalAppStrings
import com.example.island.model.IslandActivity
import com.example.island.model.IslandPresentationMode
import com.example.island.model.NotificationActionItem
import com.example.island.ui.AllEventsFullScreenOverlay
import com.example.island.ui.DynamicIslandView
import com.example.island.ui.IslandInteractionCallbacks
import com.example.ui.theme.DynamicIslandTheme

class IslandOverlayWindowHost(
    private val context: Context,
    private val windowType: Int,
    private val engine: IslandStateEngine,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: View? = null
    private var composeChild: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    val isAttached: Boolean
        get() = overlayView != null

    fun attach() {
        if (overlayView != null) return

        val initialState = engine.uiState.value
        val initialSettings = initialState.settings
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            baseFlags(
                isFocusable = false,
                watchOutsideTouch = initialState.presentationMode == IslandPresentationMode.EXPANDED &&
                    !initialState.isAllEventsOpen,
                isTouchable = initialState.presentationMode != IslandPresentationMode.HIDDEN ||
                    initialState.isAllEventsOpen
            ),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dpToPx(initialSettings.offsetXdp)
            y = dpToPx(initialSettings.offsetYdp)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val callbacks = object : IslandInteractionCallbacks {
            override fun onPrimaryTap() = engine.onPrimaryTap()
            override fun onPrimaryLongPress() = engine.onPrimaryLongPress()
            override fun onSecondaryTap() = engine.onSecondaryBubbleTap()
            override fun onSecondarySwipeLeft() = engine.onSecondarySwipeLeft()
            override fun onSecondarySwipeDown() = engine.openAllEventsList()
            override fun onCloseAllEvents() = engine.closeAllEventsList()
            override fun onSelectActivityFromList(activityId: String) =
                engine.selectActivityFromList(activityId)
            override fun onDismissActivityFromList(activityId: String) =
                engine.dismissActivityById(activityId)
            override fun onCollapse() = engine.collapse()
            override fun onExpand() = engine.expand()
            override fun onSwipeDismiss() = engine.onSwipeDismiss()
            override fun onMediaPlayPause() = engine.mediaPlayPause()
            override fun onMediaNext() = engine.mediaNext()
            override fun onMediaPrevious() = engine.mediaPrevious()
            override fun onMediaSeek(positionMs: Long) = engine.mediaSeekTo(positionMs)
            override fun onOpenMedia(media: IslandActivity.Media) = engine.openMedia(media)
            override fun onOpenNotification(notification: IslandActivity.Notification) =
                engine.openNotification(notification)
            override fun onDismissNotification() = engine.dismissNotification()
            override fun onNotificationAction(action: NotificationActionItem) =
                engine.onNotificationActionClick(action)
            override fun onSubmitInlineReply(text: String) = engine.submitInlineReply(text)
            override fun onCancelInlineReply() = engine.cancelInlineReply()
            override fun onNextNotificationInStack() = engine.nextNotificationInStack()
            override fun onPreviousNotificationInStack() = engine.previousNotificationInStack()
            override fun onOpenNavigation(nav: IslandActivity.Navigation) = engine.openNavigation(nav)
            override fun onOpenDownload(download: IslandActivity.DownloadProgress) =
                engine.openDownload(download)
            override fun onOpenCall(call: IslandActivity.Call) = engine.openCall(call)
            override fun onAcceptCall() = engine.acceptCall()
            override fun onEndCall() = engine.endOrDeclineCall()
            override fun onToggleCallMute() = engine.toggleCallMute()
            override fun onToggleTimerPause() = engine.toggleTimerPause()
            override fun onCancelTimer() = engine.cancelTimer()
            override fun onToggleStopwatchPause() = engine.toggleStopwatchPause()
            override fun onLapStopwatch() = engine.lapStopwatch()
            override fun onResetStopwatch() = engine.resetStopwatch()
            override fun onDisconnectCast() = engine.disconnectCast()
            override fun onSetTorchStrength(level: Int) = engine.setTorchStrength(level)
            override fun onTurnOffTorch() = engine.turnOffTorch()
            override fun onStopScreenRecording() = engine.stopScreenRecording()
            override fun onStopVoiceMemo() = engine.stopVoiceMemo()
        }

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE &&
                    engine.uiState.value.presentationMode == IslandPresentationMode.EXPANDED &&
                    !engine.uiState.value.isAllEventsOpen
                ) {
                    engine.collapse()
                }
                false
            }

            setContent {
                val state by engine.uiState.collectAsStateWithLifecycle()
                val appStrings = AppStrings.forLanguage(state.settings.appLanguage)
                CompositionLocalProvider(LocalAppStrings provides appStrings) {
                    DynamicIslandTheme {
                        Box(
                            modifier = if (state.isAllEventsOpen) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier
                                    .wrapContentSize(align = Alignment.TopCenter)
                                    .padding(start = 8.dp, end = 8.dp, bottom = 10.dp)
                            },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            if (state.isAllEventsOpen) {
                                AllEventsFullScreenOverlay(
                                    state = state,
                                    callbacks = callbacks
                                )
                            } else {
                                DynamicIslandView(
                                    state = state,
                                    callbacks = callbacks
                                )
                            }
                        }
                    }
                }
            }
        }

        val rootContainer = object : FrameLayout(context) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                if (ev.action == MotionEvent.ACTION_OUTSIDE &&
                    engine.uiState.value.presentationMode == IslandPresentationMode.EXPANDED &&
                    !engine.uiState.value.isAllEventsOpen
                ) {
                    engine.collapse()
                }
                return super.dispatchTouchEvent(ev)
            }

            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK &&
                    event.action == KeyEvent.ACTION_UP &&
                    engine.uiState.value.isAllEventsOpen
                ) {
                    engine.closeAllEventsList()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
            clipChildren = false
            clipToPadding = false
            composeView.clipToOutline = false
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.CENTER_HORIZONTAL
                )
            )
        }

        composeChild = composeView
        overlayView = rootContainer
        try {
            windowManager.addView(rootContainer, params)
        } catch (_: Throwable) {
            composeChild = null
            overlayView = null
            layoutParams = null
        }
    }

    fun updateLayout(
        offsetXdp: Float,
        offsetYdp: Float,
        mode: IslandPresentationMode,
        needsKeyboardFocus: Boolean,
        isAllEventsOpen: Boolean = false
    ) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val targetSize = if (isAllEventsOpen) {
            WindowManager.LayoutParams.MATCH_PARENT
        } else {
            WindowManager.LayoutParams.WRAP_CONTENT
        }
        composeChild?.let { child ->
            val childLp = child.layoutParams as FrameLayout.LayoutParams
            val desiredChildSize = if (isAllEventsOpen) {
                FrameLayout.LayoutParams.MATCH_PARENT
            } else {
                FrameLayout.LayoutParams.WRAP_CONTENT
            }
            val desiredGravity = if (isAllEventsOpen) {
                Gravity.FILL
            } else {
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            }
            if (childLp.width != desiredChildSize ||
                childLp.height != desiredChildSize ||
                childLp.gravity != desiredGravity
            ) {
                childLp.width = desiredChildSize
                childLp.height = desiredChildSize
                childLp.gravity = desiredGravity
                child.layoutParams = childLp
            }
        }
        val newX = if (isAllEventsOpen) 0 else dpToPx(offsetXdp)
        val newY = if (isAllEventsOpen) 0 else dpToPx(offsetYdp)
        val newFlags = baseFlags(
            isFocusable = needsKeyboardFocus || isAllEventsOpen,
            watchOutsideTouch = mode == IslandPresentationMode.EXPANDED && !isAllEventsOpen,
            isTouchable = mode != IslandPresentationMode.HIDDEN || isAllEventsOpen
        )

        if (params.width != targetSize ||
            params.height != targetSize ||
            params.x != newX ||
            params.y != newY ||
            params.flags != newFlags
        ) {
            params.width = targetSize
            params.height = targetSize
            params.x = newX
            params.y = newY
            params.flags = newFlags
            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Throwable) {
            }
        }
    }

    fun detach() {
        val view = overlayView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Throwable) {
        }
        composeChild = null
        overlayView = null
        layoutParams = null
    }

    private fun baseFlags(
        isFocusable: Boolean,
        watchOutsideTouch: Boolean,
        isTouchable: Boolean
    ): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (watchOutsideTouch) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        if (!isTouchable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        if (!isFocusable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        return flags
    }

    private fun dpToPx(dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics
        ).toInt()
    }
}
