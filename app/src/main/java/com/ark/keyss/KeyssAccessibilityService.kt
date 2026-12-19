package com.ark.keyss

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.EditorInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

object TrackpadController {
    internal var service: KeyssAccessibilityService? = null
    internal var imeService: KeyssInputMethodService? = null

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected

    private val _mode = MutableStateFlow(KeyboardMode.LETTERS)
    val mode: StateFlow<KeyboardMode> = _mode

    private val _isMinimized = MutableStateFlow(false)
    val isMinimized: StateFlow<Boolean> = _isMinimized

    private val _uiMovedToTop = MutableStateFlow(false)
    val uiMovedToTop: StateFlow<Boolean> = _uiMovedToTop

    private val _isKeyboardLocked = MutableStateFlow(false)
    val isKeyboardLocked: StateFlow<Boolean> = _isKeyboardLocked

    private val _isTrackpadShiftActive = MutableStateFlow(false)
    val isTrackpadShiftActive: StateFlow<Boolean> = _isTrackpadShiftActive

    private val _imeAction = MutableStateFlow(EditorInfo.IME_ACTION_UNSPECIFIED)
    val imeAction: StateFlow<Int> = _imeAction

    private val _autoCapsEvent = MutableStateFlow(false to 0L)
    val autoCapsEvent: StateFlow<Pair<Boolean, Long>> = _autoCapsEvent

    private val _wordSuggestions = MutableStateFlow<List<String>>(emptyList())
    val wordSuggestions: StateFlow<List<String>> = _wordSuggestions

    @Volatile
    var keyboardTopY: Int = 0

    @Volatile
    private var _isSettingsOpen: Boolean = false
    val isSettingsOpen: Boolean
        get() = _isSettingsOpen

    @Volatile
    private var _isImeVisible: Boolean = true
    val isImeVisible: Boolean
        get() = _isImeVisible

    fun setImeVisible(visible: Boolean) {
        _isImeVisible = visible
        updateCursorAndOverlayState()
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen = open
        if (!open) {
            updateCursorAndOverlayState()
        }
    }

    fun openSettings(context: Context) {
        _isSettingsOpen = true
        _isImeVisible = false
        service?.hideCursorOverlay()
        imeService?.hideForSettings()
        try {
            val intent = Intent(context, SettingsActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            _isSettingsOpen = false
        }
    }

    internal fun onServiceBound(svc: KeyssAccessibilityService?) {
        service = svc
        _isServiceConnected.value = (svc != null)
        if (svc != null) {
            updateCursorAndOverlayState()
        }
    }

    internal fun updateEditorContext(imeAction: Int, shouldAutoCap: Boolean) {
        _imeAction.value = imeAction
        val nextSeq = _autoCapsEvent.value.second + 1L
        _autoCapsEvent.value = shouldAutoCap to nextSeq
    }

    internal fun updateAutoCaps(shouldAutoCap: Boolean) {
        val nextSeq = _autoCapsEvent.value.second + 1L
        _autoCapsEvent.value = shouldAutoCap to nextSeq
    }

    internal fun updateSuggestions(suggestions: List<String>) {
        if (_wordSuggestions.value != suggestions) {
            _wordSuggestions.value = suggestions
        }
    }

    fun acceptSuggestion(word: String) {
        imeService?.acceptSuggestion(word)
    }

    internal fun backspaceOneAndCapture(): KeyssInputMethodService.BackspaceCapture? {
        return imeService?.backspaceOneAndCapture()
    }

    fun deletePreviousWord(): String? {
        return imeService?.deletePreviousWord()
    }

    fun commitDirectText(text: String) {
        imeService?.commitDirectText(text)
    }

    fun refreshCursorAppearance() {
        service?.refreshCursorAppearance()
    }

    fun setMode(newMode: KeyboardMode) {
        val prevMode = _mode.value
        if (newMode != KeyboardMode.TRACKPAD && newMode != KeyboardMode.SYMBOLS_2 && _isTrackpadShiftActive.value) {
            _isTrackpadShiftActive.value = false
            service?.setShiftIndicator(false)
        }
        if (newMode == KeyboardMode.TRACKPAD) {
            _isImeVisible = true
        }
        _mode.value = newMode
        updateCursorAndOverlayState()
        if (newMode == KeyboardMode.LETTERS && prevMode != KeyboardMode.LETTERS) {
            imeService?.refreshEditorUiState()
        }
    }

    fun setMinimized(minimized: Boolean) {
        _isMinimized.value = minimized
        imeService?.refreshInsets()
        updateCursorAndOverlayState()
    }

    fun toggleMoveUiToTop() {
        val next = !_uiMovedToTop.value
        _uiMovedToTop.value = next
        if (next) {
            imeService?.keepImeWindowAlive()
        }
        service?.moveUiToTop(next)
    }

    fun reapplyMoveUiToTop() {
        if (_uiMovedToTop.value) {
            service?.moveUiToTop(true)
        }
    }

    fun setKeyboardLocked(locked: Boolean) {
        _isKeyboardLocked.value = locked
        if (locked) {
            imeService?.keepImeWindowAlive()
        }
        updateCursorAndOverlayState()
    }

    fun toggleKeyboardLocked(): Boolean {
        val next = !_isKeyboardLocked.value
        setKeyboardLocked(next)
        return next
    }

    fun setTrackpadShift(active: Boolean) {
        val wasActive = _isTrackpadShiftActive.value
        _isTrackpadShiftActive.value = active
        service?.setShiftIndicator(active)
        if (active && !wasActive) {
            service?.onShiftActivated()
        }
    }

    fun toggleTrackpadShift(): Boolean {
        val next = !_isTrackpadShiftActive.value
        setTrackpadShift(next)
        return next
    }

    fun updateCursorAndOverlayState() {
        val shouldShowCursor = (_mode.value == KeyboardMode.TRACKPAD) && !_isMinimized.value && _isImeVisible
        if (shouldShowCursor) {
            service?.showCursorOverlay()
        } else {
            service?.hideCursorOverlay()
        }
    }

    fun dispatchKeyAction(action: KeyAction, ctrlActive: Boolean, altActive: Boolean) {
        if (action is KeyAction.HideKeyboard) {
            setKeyboardLocked(false)
            setMinimized(false)
            setMode(KeyboardMode.LETTERS)
            hideCursor()
        }
        imeService?.dispatchFromController(action, ctrlActive, altActive)
    }

    fun showCursor() {
        service?.showCursorOverlay()
    }

    fun hideCursor() {
        service?.hideCursorOverlay()
    }

    fun moveCursorBy(dx: Float, dy: Float) {
        service?.moveCursorBy(dx, dy)
    }

    fun getCursorPosition(): Pair<Float, Float> {
        return service?.getCursorPosition() ?: (0f to 0f)
    }

    fun setCursorPosition(x: Float, y: Float) {
        service?.setCursorPosition(x, y)
    }

    fun performSingleClick() {
        if (_isTrackpadShiftActive.value) {
            service?.performShiftClick()
            return
        }
        service?.performSingleClick()
    }

    fun performRightClick() {
        service?.performRightClick()
    }

    fun performThreeFingerTap() {
        service?.performThreeFingerTap()
    }

    fun performThreeFingerBack() {
        service?.performThreeFingerBack()
    }

    fun performThreeFingerForward() {
        service?.performThreeFingerForward()
    }

    fun scrollBy(dx: Float, dy: Float) {
        service?.scrollBy(dx, dy)
    }

    fun endScroll() {
        service?.endScroll()
    }

    fun startDrag(startX: Float, startY: Float) {
        service?.startDrag(startX, startY)
    }

    fun dragBy(dx: Float, dy: Float) {
        service?.dragBy(dx, dy)
    }

    fun endDrag() {
        service?.endDrag()
    }

    fun cancelActiveGestures() {
        service?.cancelActiveGestures()
    }
}

class KeyssAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var displayManager: DisplayManager? = null
    private val reusableMetrics = DisplayMetrics()

    @Volatile
    private var isUnbound = false

    private var cursorView: CursorOverlayView? = null
    private var isCursorAttached = false

    @Volatile
    private var cursorX = 500f

    @Volatile
    private var cursorY = 600f
    private var screenWidth = 1080
    private var screenHeight = 2400

    // Two-finger continuous scroll state
    private var isScrollingGesture = false
    private var isDispatchingScroll = false
    private var activeScrollStroke: GestureDescription.StrokeDescription? = null
    private var scrollTouchX = 0f
    private var scrollTouchY = 0f
    private var pendingScrollDx = 0f
    private var pendingScrollDy = 0f
    private var lastVelocityX = 0f
    private var lastVelocityY = 0f
    private var consecutiveScrollCancels = 0

    // One-finger hold + second-finger move (Click-and-Drag) state
    private var isDraggingGesture = false
    private var dragTouchX = 0f
    private var dragTouchY = 0f

    // Last caret position placed by a trackpad click (for MacBook-style Shift + Click selection)
    private var lastCaretX = 0f
    private var lastCaretY = 0f
    private var hasLastCaret = false
    private var hasActiveShiftSelection = false

    // Multi-tap (double-click / triple-click) coordinate lock
    private var lastTapTimeMs = 0L
    private var lastTapX = 0f
    private var lastTapY = 0f
    private var consecutiveTapCount = 0

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isUnbound = false
        KeyssSettings.init(this)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isUnbound = false
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        updateScreenBounds()
        cursorX = screenWidth / 2f
        cursorY = screenHeight / 3f
        TrackpadController.onServiceBound(this)
    }

    private fun cleanupOnTeardown() {
        isUnbound = true
        mainHandler.removeCallbacksAndMessages(null)
        isScrollingGesture = false
        isDispatchingScroll = false
        activeScrollStroke = null
        consecutiveScrollCancels = 0
        isDraggingGesture = false
        hasActiveShiftSelection = false
        consecutiveTapCount = 0
        hideCursorOverlayImmediate()
        if (TrackpadController.service === this) {
            TrackpadController.onServiceBound(null)
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cleanupOnTeardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanupOnTeardown()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not needed
    }

    override fun onInterrupt() {
        // Not needed
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        runOnMain {
            if (isUnbound) return@runOnMain
            updateScreenBounds()
            cursorX = cursorX.coerceIn(2f, (screenWidth - 2).toFloat())
            cursorY = cursorY.coerceIn(2f, (screenHeight - 2).toFloat())
            cursorView?.updatePosition(cursorX, cursorY)
        }
    }

    private fun syncBoundsFromCursorViewIfNeeded() {
        val v = cursorView
        if (v != null && v.width > 0 && v.height > 0) {
            if (v.width != screenWidth || v.height != screenHeight) {
                screenWidth = v.width
                screenHeight = v.height
            }
        }
    }

    private fun updateScreenBounds() {
        val v = cursorView
        if (v != null && v.width > 0 && v.height > 0) {
            screenWidth = v.width
            screenHeight = v.height
            return
        }
        val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        if (defaultDisplay != null) {
            @Suppress("DEPRECATION")
            defaultDisplay.getRealMetrics(reusableMetrics)
            if (reusableMetrics.widthPixels > 0 && reusableMetrics.heightPixels > 0) {
                screenWidth = reusableMetrics.widthPixels
                screenHeight = reusableMetrics.heightPixels
                return
            }
        }
        val wm = windowManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            screenWidth = bounds.width()
            screenHeight = bounds.height()
        } else {
            val resMetrics = resources.displayMetrics
            screenWidth = resMetrics.widthPixels
            screenHeight = resMetrics.heightPixels
        }
    }

    fun showCursorOverlay() {
        runOnMain {
            if (!isUnbound) {
                showCursorOverlayImmediate()
            }
        }
    }

    private fun showCursorOverlayImmediate() {
        updateScreenBounds()
        if (cursorX <= 0f || cursorX >= screenWidth || cursorY <= 0f || cursorY >= screenHeight) {
            cursorX = screenWidth / 2f
            cursorY = screenHeight / 3f
        }

        if (isCursorAttached && cursorView != null) {
            cursorView?.visibility = View.VISIBLE
            cursorView?.setShiftActive(TrackpadController.isTrackpadShiftActive.value)
            cursorView?.updatePosition(cursorX, cursorY)
            return
        }

        val wm = windowManager ?: return
        val view = CursorOverlayView(this).apply {
            setShiftActive(TrackpadController.isTrackpadShiftActive.value)
            updatePosition(cursorX, cursorY)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        try {
            wm.addView(view, params)
            cursorView = view
            isCursorAttached = true
        } catch (_: Exception) {
        }
    }

    fun hideCursorOverlay() {
        runOnMain {
            hideCursorOverlayImmediate()
        }
    }

    private fun hideCursorOverlayImmediate() {
        isDraggingGesture = false
        isScrollingGesture = false
        activeScrollStroke = null
        val wm = windowManager
        val view = cursorView
        if (isCursorAttached && wm != null && view != null) {
            try {
                wm.removeView(view)
            } catch (_: Exception) {
            }
        }
        cursorView = null
        isCursorAttached = false
    }

    fun getCursorPosition(): Pair<Float, Float> = cursorX to cursorY

    fun setCursorPosition(x: Float, y: Float) {
        runOnMain {
            syncBoundsFromCursorViewIfNeeded()
            cursorX = x.coerceIn(2f, (screenWidth - 2).toFloat())
            cursorY = y.coerceIn(2f, (screenHeight - 2).toFloat())
            cursorView?.updatePosition(cursorX, cursorY)
        }
    }

    private fun computeCursorGain(speed: Float): Float {
        val cfg = KeyssSettings.config.value
        val baseGain = if (cfg.trackpadPrecisionAim) {
            if (speed < 4.0f) {
                val t = (speed / 4.0f).coerceIn(0f, 1f)
                0.42f + 0.93f * t * t
            } else {
                1.35f + min((speed - 4.0f) * 0.052f, 1.85f)
            }
        } else {
            1.35f + min(speed * 0.045f, 1.65f)
        }
        return baseGain * cfg.trackpadCursorSpeed
    }

    fun moveCursorBy(dx: Float, dy: Float) {
        runOnMain {
            syncBoundsFromCursorViewIfNeeded()
            val gain = computeCursorGain(hypot(dx, dy))
            cursorX = (cursorX + dx * gain).coerceIn(2f, (screenWidth - 2).toFloat())
            cursorY = (cursorY + dy * gain).coerceIn(2f, (screenHeight - 2).toFloat())
            cursorView?.updatePosition(cursorX, cursorY)
        }
    }

    fun scrollBy(dx: Float, dy: Float) {
        runOnMain {
            if (isUnbound) return@runOnMain
            syncBoundsFromCursorViewIfNeeded()
            val cfg = KeyssSettings.config.value
            val dir = if (cfg.trackpadNaturalScroll) 1f else -1f
            val scrollGain = 2.2f * cfg.trackpadScrollSpeed * dir
            val scaledDx = dx * scrollGain
            val scaledDy = dy * scrollGain
            pendingScrollDx += scaledDx
            pendingScrollDy += scaledDy
            lastVelocityX = scaledDx
            lastVelocityY = scaledDy
            isScrollingGesture = true
            consecutiveScrollCancels = 0

            if (!isDispatchingScroll) {
                pumpScrollStroke()
            }
        }
    }

    fun endScroll() {
        runOnMain {
            isScrollingGesture = false
            if (!isDispatchingScroll && activeScrollStroke == null) {
                pendingScrollDx = 0f
                pendingScrollDy = 0f
                lastVelocityX = 0f
                lastVelocityY = 0f
            }
        }
    }

    fun cancelActiveGestures() {
        runOnMain {
            isDraggingGesture = false
            cursorView?.stopSelectionPreview()
            isScrollingGesture = false
            pendingScrollDx = 0f
            pendingScrollDy = 0f
            lastVelocityX = 0f
            lastVelocityY = 0f
        }
    }

    private fun pumpScrollStroke() {
        if (!isScrollingGesture && activeScrollStroke == null && hypot(pendingScrollDx, pendingScrollDy) < 1f) {
            isDispatchingScroll = false
            return
        }

        isDispatchingScroll = true
        val minX = 60f
        val maxX = (screenWidth - 60).coerceAtLeast(120).toFloat()
        val minY = 100f
        val maxY = (screenHeight - 100).coerceAtLeast(200).toFloat()

        if (activeScrollStroke == null) {
            scrollTouchX = cursorX.coerceIn(minX, maxX)
            scrollTouchY = cursorY.coerceIn(minY, maxY)
        }

        val stepDx: Float
        val stepDy: Float
        if (isScrollingGesture) {
            stepDx = pendingScrollDx
            stepDy = pendingScrollDy
            pendingScrollDx = 0f
            pendingScrollDy = 0f
            if (abs(stepDx) < 0.5f && abs(stepDy) < 0.5f) {
                lastVelocityX *= 0.3f
                lastVelocityY *= 0.3f
            }
        } else {
            stepDx = pendingScrollDx + lastVelocityX * 1.8f
            stepDy = pendingScrollDy + lastVelocityY * 1.8f
            pendingScrollDx = 0f
            pendingScrollDy = 0f
            lastVelocityX = 0f
            lastVelocityY = 0f
        }

        val targetX = (scrollTouchX + stepDx).coerceIn(minX, maxX)
        val targetY = (scrollTouchY + stepDy).coerceIn(minY, maxY)

        val hitEdge = (targetY <= minY + 2f || targetY >= maxY - 2f || targetX <= minX + 2f || targetX >= maxX - 2f)
        val willContinue = isScrollingGesture && !hitEdge

        val path = Path().apply {
            moveTo(scrollTouchX, scrollTouchY)
            lineTo(targetX, targetY)
        }

        scrollTouchX = targetX
        scrollTouchY = targetY

        val strokeDuration = 38L
        val nextStroke = try {
            val prev = activeScrollStroke
            if (prev == null) {
                GestureDescription.StrokeDescription(path, 0L, strokeDuration, willContinue)
            } else {
                prev.continueStroke(path, 0L, strokeDuration, willContinue)
            }
        } catch (_: Exception) {
            activeScrollStroke = null
            isDispatchingScroll = false
            return
        }

        activeScrollStroke = if (willContinue) nextStroke else null

        val gesture = GestureDescription.Builder()
            .addStroke(nextStroke)
            .build()

        val dispatched = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    super.onCompleted(gestureDescription)
                    consecutiveScrollCancels = 0
                    if (!isUnbound) {
                        pumpScrollStroke()
                    }
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    super.onCancelled(gestureDescription)
                    activeScrollStroke = null
                    isDispatchingScroll = false
                    consecutiveScrollCancels++
                    if (!isUnbound && isScrollingGesture && consecutiveScrollCancels < 6) {
                        mainHandler.postDelayed({
                            if (!isUnbound && isScrollingGesture && !isDispatchingScroll) {
                                pumpScrollStroke()
                            }
                        }, 16L)
                    }
                }
            },
            mainHandler
        )

        if (!dispatched) {
            activeScrollStroke = null
            isDispatchingScroll = false
        }
    }

    fun startDrag(startX: Float, startY: Float) {
        runOnMain {
            if (isUnbound) return@runOnMain
            updateScreenBounds()
            val minX = 2f
            val maxX = (screenWidth - 2).coerceAtLeast(10).toFloat()
            val minY = 2f
            val maxY = (screenHeight - 2).coerceAtLeast(10).toFloat()

            if (!isDraggingGesture) {
                dragTouchX = startX.coerceIn(minX, maxX)
                dragTouchY = startY.coerceIn(minY, maxY)
            }
            isDraggingGesture = true
            cursorView?.startSelectionPreview(dragTouchX, dragTouchY)
        }
    }

    fun dragBy(dx: Float, dy: Float) {
        runOnMain {
            syncBoundsFromCursorViewIfNeeded()
            val gain = computeCursorGain(hypot(dx, dy))
            cursorX = (cursorX + dx * gain).coerceIn(2f, (screenWidth - 2).toFloat())
            cursorY = (cursorY + dy * gain).coerceIn(2f, (screenHeight - 2).toFloat())
            cursorView?.updatePosition(cursorX, cursorY)
        }
    }

    fun endDrag() {
        runOnMain {
            if (!isDraggingGesture || isUnbound) return@runOnMain
            isDraggingGesture = false
            consecutiveTapCount = 0
            cursorView?.stopSelectionPreview()

            val startX = dragTouchX
            val startY = dragTouchY
            val endX = cursorX
            val endY = cursorY
            val dist = hypot(endX - startX, endY - startY)
            if (dist < 6f) return@runOnMain

            // Dispatch after fingers lift so Android's MotionEventInjector does not cancel the tap:
            // 1) Tap at (startX, startY) to focus the editor/input and place the caret at the selection start
            // 2) Send Shift + Arrow keys over InputConnection to select from (startX, startY) to (endX, endY)
            mainHandler.postDelayed({
                if (isUnbound) return@postDelayed
                dispatchTapAt(
                    x = startX,
                    y = startY,
                    retriesLeft = 2,
                    onComplete = {
                        mainHandler.postDelayed({
                            if (isUnbound) return@postDelayed
                            TrackpadController.imeService?.performTextSelectionByDelta(
                                dxPx = endX - startX,
                                dyPx = endY - startY
                            )
                            lastCaretX = endX
                            lastCaretY = endY
                            hasLastCaret = true
                            if (TrackpadController.isKeyboardLocked.value) {
                                TrackpadController.imeService?.keepImeWindowAlive(reapplyShift = false)
                            }
                        }, 85L)
                    }
                )
            }, 35L)
        }
    }

    fun onShiftActivated() {
        runOnMain {
            if (!hasLastCaret) {
                lastCaretX = cursorX
                lastCaretY = cursorY
            }
        }
    }

    fun performShiftClick() {
        mainHandler.postDelayed({
            if (isUnbound) return@postDelayed
            consecutiveTapCount = 0
            val targetX = cursorX
            val targetY = cursorY
            val startX = lastCaretX
            val startY = lastCaretY
            val dist = hypot(targetX - startX, targetY - startY)
            cursorView?.animateClick(isDouble = false)
            if (dist < 4f) return@postDelayed

            if (hasLastCaret && !hasActiveShiftSelection) {
                hasActiveShiftSelection = true
                TrackpadController.imeService?.performTextSelectionByDelta(
                    dxPx = targetX - startX,
                    dyPx = targetY - startY
                )
                if (TrackpadController.isKeyboardLocked.value) {
                    TrackpadController.imeService?.keepImeWindowAlive(reapplyShift = false)
                }
            } else {
                // Re-anchor at the first cursor (startX, startY), then select to the new tap (targetX, targetY)
                dispatchTapAt(
                    x = startX,
                    y = startY,
                    retriesLeft = 2,
                    onComplete = {
                        mainHandler.postDelayed({
                            if (isUnbound) return@postDelayed
                            hasLastCaret = true
                            hasActiveShiftSelection = true
                            TrackpadController.imeService?.performTextSelectionByDelta(
                                dxPx = targetX - startX,
                                dyPx = targetY - startY
                            )
                            if (TrackpadController.isKeyboardLocked.value) {
                                TrackpadController.imeService?.keepImeWindowAlive(reapplyShift = false)
                            }
                        }, 85L)
                    }
                )
            }
        }, 30L)
    }

    fun setShiftIndicator(active: Boolean) {
        runOnMain {
            if (!active) {
                hasActiveShiftSelection = false
            }
            cursorView?.setShiftActive(active)
        }
    }

    fun refreshCursorAppearance() {
        runOnMain {
            cursorView?.invalidate()
        }
    }

    fun performSingleClick() {
        runOnMain {
            if (isUnbound) return@runOnMain
            val now = System.currentTimeMillis()
            val isMultiTap = (now - lastTapTimeMs <= 380L) &&
                hypot(cursorX - lastTapX, cursorY - lastTapY) <= 42f
            val tapX: Float
            val tapY: Float
            if (isMultiTap) {
                consecutiveTapCount++
                // Lock exact coordinates so rapid double-click / triple-click hits the identical point
                tapX = lastTapX
                tapY = lastTapY
            } else {
                consecutiveTapCount = 1
                tapX = cursorX
                tapY = cursorY
                lastTapX = tapX
                lastTapY = tapY
            }
            lastTapTimeMs = now
            val isDoubleOrMore = consecutiveTapCount >= 2
            val postDelayMs = if (isDoubleOrMore) 10L else 28L
            val strokeDurationMs = if (isDoubleOrMore) 26L else 40L

            mainHandler.postDelayed({
                if (isUnbound) return@postDelayed
                lastCaretX = tapX
                lastCaretY = tapY
                hasLastCaret = true
                hasActiveShiftSelection = false
                cursorView?.animateClick(isDouble = isDoubleOrMore)
                dispatchTapAt(
                    x = tapX,
                    y = tapY,
                    retriesLeft = 2,
                    durationMs = strokeDurationMs,
                    onComplete = {
                        if (TrackpadController.isKeyboardLocked.value) {
                            TrackpadController.imeService?.keepImeWindowAlive(reapplyShift = false)
                        }
                    }
                )
            }, postDelayMs)
        }
    }

    fun moveUiToTop(moveUp: Boolean) {
        mainHandler.postDelayed({
            if (!isUnbound) {
                dispatchMoveUiToTop(moveUp = moveUp, retriesLeft = 2)
            }
        }, 35L)
    }

    private fun dispatchMoveUiToTop(moveUp: Boolean, retriesLeft: Int) {
        if (isUnbound) return
        updateScreenBounds()
        // Always swipe along the right-hand non-scrollable sidebar area (38px from right edge)
        // so it never gets captured by the scrollable Monaco SQL editor or Table Data rows in the center.
        val swipeX = (screenWidth - 38f).coerceAtLeast(100f)
        val measuredKbTop = TrackpadController.keyboardTopY
        val kbTop = if (measuredKbTop in 200 until (screenHeight - 180)) {
            measuredKbTop.toFloat()
        } else {
            screenHeight * 0.65f
        }

        val startY: Float
        val endY: Float

        if (moveUp) {
            // Start 40px above the top edge of the keyboard and drag up toward the top
            startY = (kbTop - 40f).coerceIn(240f, (screenHeight - 100).toFloat())
            endY = 140f.coerceAtMost(startY - 120f)
        } else {
            // Swipe downward from upper sidebar back to just above the keyboard
            startY = 180f
            endY = (kbTop - 40f).coerceIn(startY + 120f, (screenHeight - 80).toFloat())
        }

        val swipePath = Path().apply {
            moveTo(swipeX, startY)
            lineTo(swipeX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(swipePath, 0L, 180L)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        val dispatched = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    super.onCancelled(gestureDescription)
                    if (retriesLeft > 0) {
                        mainHandler.postDelayed({
                            dispatchMoveUiToTop(moveUp, retriesLeft - 1)
                        }, 45L)
                    }
                }
            },
            mainHandler
        )

        if (!dispatched && retriesLeft > 0) {
            mainHandler.postDelayed({
                dispatchMoveUiToTop(moveUp, retriesLeft - 1)
            }, 45L)
        }
    }

    fun performRightClick() {
        mainHandler.postDelayed({
            if (isUnbound) return@postDelayed
            consecutiveTapCount = 0
            val x = cursorX
            val y = cursorY
            cursorView?.animateClick(isDouble = true)
            dispatchRightClickAt(x = x, y = y, retriesLeft = 2)
        }, 30L)
    }

    /**
     * 3-Finger Tap: Linux/X11-style middle-click paste — clicks at the cursor to focus/place
     * the caret, then immediately pastes clipboard content.
     */
    fun performThreeFingerTap() {
        mainHandler.postDelayed({
            if (isUnbound) return@postDelayed
            consecutiveTapCount = 0
            val x = cursorX
            val y = cursorY
            lastCaretX = x
            lastCaretY = y
            hasLastCaret = true
            hasActiveShiftSelection = false
            cursorView?.animateClick(isDouble = true)
            dispatchTapAt(
                x = x,
                y = y,
                retriesLeft = 2,
                durationMs = 35L,
                onComplete = {
                    mainHandler.postDelayed({
                        if (isUnbound) return@postDelayed
                        TrackpadController.imeService?.dispatchFromController(
                            KeyAction.EditCommand(EditCommandType.PASTE),
                            ctrlActive = false,
                            altActive = false
                        )
                        if (TrackpadController.isKeyboardLocked.value) {
                            TrackpadController.imeService?.keepImeWindowAlive(reapplyShift = false)
                        }
                    }, 70L)
                }
            )
        }, 30L)
    }

    fun performThreeFingerBack() {
        mainHandler.postDelayed({
            if (isUnbound) return@postDelayed
            consecutiveTapCount = 0
            val sentToApp = TrackpadController.imeService?.sendBrowserBack() == true
            if (!sentToApp) {
                try {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                } catch (_: Exception) {
                }
            }
            if (TrackpadController.isKeyboardLocked.value) {
                mainHandler.postDelayed({
                    if (!isUnbound && TrackpadController.isKeyboardLocked.value) {
                        TrackpadController.imeService?.keepImeWindowAlive(reapplyShift = false)
                    }
                }, 120L)
            }
        }, 20L)
    }

    fun performThreeFingerForward() {
        mainHandler.postDelayed({
            if (isUnbound) return@postDelayed
            consecutiveTapCount = 0
            TrackpadController.imeService?.sendBrowserForward()
            if (TrackpadController.isKeyboardLocked.value) {
                mainHandler.postDelayed({
                    if (!isUnbound && TrackpadController.isKeyboardLocked.value) {
                        TrackpadController.imeService?.keepImeWindowAlive(reapplyShift = false)
                    }
                }, 120L)
            }
        }, 20L)
    }

    private fun dispatchRightClickAt(x: Float, y: Float, retriesLeft: Int) {
        if (isUnbound) return
        updateScreenBounds()
        val safeX = x.coerceIn(1f, (screenWidth - 1).toFloat())
        val safeY = y.coerceIn(1f, (screenHeight - 1).toFloat())

        val rightClickPath = Path().apply {
            moveTo(safeX, safeY)
            lineTo(safeX, safeY)
        }
        // Android/Chromium GestureDetector schedules LONG_PRESS at downTime + TAP_TIMEOUT (100-180ms)
        // + LONGPRESS_TIMEOUT (500ms) = 600-680ms. Holding stationary for 750ms triggers GestureLongPress -> `contextmenu`.
        val stroke = GestureDescription.StrokeDescription(rightClickPath, 0L, 750L)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        val dispatched = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    super.onCompleted(gestureDescription)
                    if (TrackpadController.isKeyboardLocked.value) {
                        TrackpadController.imeService?.keepImeWindowAlive(reapplyShift = false)
                    }
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    super.onCancelled(gestureDescription)
                    if (retriesLeft > 0) {
                        mainHandler.postDelayed({
                            dispatchRightClickAt(x, y, retriesLeft - 1)
                        }, 45L)
                    }
                }
            },
            mainHandler
        )

        if (!dispatched && retriesLeft > 0) {
            mainHandler.postDelayed({
                dispatchRightClickAt(x, y, retriesLeft - 1)
            }, 45L)
        }
    }

    private fun dispatchTapAt(
        x: Float,
        y: Float,
        retriesLeft: Int = 2,
        durationMs: Long = 45L,
        onComplete: (() -> Unit)?
    ) {
        if (isUnbound) return
        updateScreenBounds()
        val safeX = x.coerceIn(1f, (screenWidth - 1).toFloat())
        val safeY = y.coerceIn(1f, (screenHeight - 1).toFloat())

        val clickPath = Path().apply {
            moveTo(safeX, safeY)
            lineTo(safeX, safeY)
        }
        val stroke = GestureDescription.StrokeDescription(clickPath, 0L, durationMs)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        val dispatched = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    super.onCompleted(gestureDescription)
                    onComplete?.invoke()
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    super.onCancelled(gestureDescription)
                    if (retriesLeft > 0) {
                        mainHandler.postDelayed({
                            dispatchTapAt(x, y, retriesLeft - 1, durationMs, onComplete)
                        }, 45L)
                    }
                }
            },
            mainHandler
        )

        if (!dispatched && retriesLeft > 0) {
            mainHandler.postDelayed({
                dispatchTapAt(x, y, retriesLeft - 1, durationMs, onComplete)
            }, 45L)
        }
    }
}

private class CursorOverlayView(context: Context) : View(context) {
    private var globalX = 500f
    private var globalY = 500f
    private val screenLoc = IntArray(2)

    private var clickRingRadius = 0f
    private var isDoubleClickAnim = false
    private var isDragging = false
    private var isShiftActive = false
    private var dragStartX = 0f
    private var dragStartY = 0f
    private val density = resources.displayMetrics.density

    private val selectionFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(65, 94, 139, 255)
    }

    private val selectionBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        color = Color.argb(210, 94, 139, 255)
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#1A1B1E")
        setShadowLayer(4f * density, 0f, 2f * density, Color.argb(130, 0, 0, 0))
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.0f * density
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = Color.WHITE
    }

    private val shiftHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.0f * density
        color = Color.argb(190, 94, 139, 255)
    }

    private val shiftBadgeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#3E67D6")
    }

    private val shiftBadgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * density
        color = Color.WHITE
    }

    private val shiftArrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }

    private val clickRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        color = Color.parseColor("#5E8BFF")
    }

    private val shiftStrokeColor = Color.parseColor("#7CA2FF")
    private val cursorPath = Path()
    private val shiftArrowPath = Path()
    private val clearClickRingRunnable = Runnable {
        clickRingRadius = 0f
        invalidate()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(clearClickRingRunnable)
        super.onDetachedFromWindow()
    }

    fun updatePosition(x: Float, y: Float) {
        globalX = x
        globalY = y
        invalidate()
    }

    fun setShiftActive(active: Boolean) {
        if (isShiftActive != active) {
            isShiftActive = active
            invalidate()
        }
    }

    fun startSelectionPreview(startX: Float, startY: Float) {
        dragStartX = startX
        dragStartY = startY
        isDragging = true
        invalidate()
    }

    fun stopSelectionPreview() {
        if (isDragging) {
            isDragging = false
            invalidate()
        }
    }

    fun animateClick(isDouble: Boolean) {
        removeCallbacks(clearClickRingRunnable)
        isDoubleClickAnim = isDouble
        clickRingRadius = 14f * density
        invalidate()
        postDelayed(clearClickRingRunnable, if (isDouble) 220L else 130L)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        getLocationOnScreen(screenLoc)
        val localX = globalX - screenLoc[0]
        val localY = globalY - screenLoc[1]
        val s = density * KeyssSettings.config.value.cursorSize.scale

        if (isDragging) {
            val startLocalX = dragStartX - screenLoc[0]
            val startLocalY = dragStartY - screenLoc[1]
            val halfLine = 8f * density
            val left = min(startLocalX, localX)
            val right = kotlin.math.max(startLocalX, localX)
            val top = if (abs(localY - startLocalY) < 12f * density) {
                startLocalY - halfLine
            } else {
                min(startLocalY, localY) - halfLine
            }
            val bottom = if (abs(localY - startLocalY) < 12f * density) {
                startLocalY + halfLine
            } else {
                kotlin.math.max(startLocalY, localY) + halfLine
            }
            canvas.drawRoundRect(
                left,
                top,
                right,
                bottom,
                4f * density,
                4f * density,
                selectionFillPaint
            )
            canvas.drawRoundRect(
                left,
                top,
                right,
                bottom,
                4f * density,
                4f * density,
                selectionBorderPaint
            )
            canvas.drawCircle(startLocalX, startLocalY, 4.5f * density, clickRingPaint)
            canvas.drawCircle(localX, localY, 11f * density, clickRingPaint)
        } else if (clickRingRadius > 0f) {
            canvas.drawCircle(localX, localY, clickRingRadius, clickRingPaint)
            if (isDoubleClickAnim) {
                canvas.drawCircle(localX, localY, clickRingRadius * 0.6f, clickRingPaint)
            }
        }

        if (isShiftActive) {
            canvas.drawCircle(localX, localY, 6.5f * s, shiftHaloPaint)
        }

        // Classic laptop pointer arrow with tip at (localX, localY)
        cursorPath.reset()
        cursorPath.moveTo(localX, localY)
        cursorPath.lineTo(localX, localY + 21f * s)
        cursorPath.lineTo(localX + 5.2f * s, localY + 16.5f * s)
        cursorPath.lineTo(localX + 9.2f * s, localY + 24.5f * s)
        cursorPath.lineTo(localX + 12.4f * s, localY + 22.8f * s)
        cursorPath.lineTo(localX + 8.4f * s, localY + 14.8f * s)
        cursorPath.lineTo(localX + 15.0f * s, localY + 14.8f * s)
        cursorPath.close()

        strokePaint.color = if (isShiftActive) shiftStrokeColor else Color.WHITE
        canvas.drawPath(cursorPath, fillPaint)
        canvas.drawPath(cursorPath, strokePaint)

        // Crisp electric-blue Shift badge right next to the cursor tail when Shift-Select is ON
        if (isShiftActive) {
            val bx = localX + 18.5f * s
            val by = localY + 20.0f * s
            val br = 6.2f * s
            canvas.drawCircle(bx, by, br, shiftBadgeFillPaint)
            canvas.drawCircle(bx, by, br, shiftBadgeStrokePaint)

            val aw = 3.4f * s
            val ah = 3.6f * s
            shiftArrowPath.reset()
            shiftArrowPath.moveTo(bx, by - ah)
            shiftArrowPath.lineTo(bx + aw, by + 0.3f * s)
            shiftArrowPath.lineTo(bx + aw * 0.45f, by + 0.3f * s)
            shiftArrowPath.lineTo(bx + aw * 0.45f, by + ah * 0.85f)
            shiftArrowPath.lineTo(bx - aw * 0.45f, by + ah * 0.85f)
            shiftArrowPath.lineTo(bx - aw * 0.45f, by + 0.3f * s)
            shiftArrowPath.lineTo(bx - aw, by + 0.3f * s)
            shiftArrowPath.close()
            canvas.drawPath(shiftArrowPath, shiftArrowPaint)
        }
    }
}
