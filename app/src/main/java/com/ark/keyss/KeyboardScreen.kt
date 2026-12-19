package com.ark.keyss

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class SamsungKeyboardColors(
    val keyboardBackground: Color,
    val standardKeyBackground: Color,
    val standardKeyPressed: Color,
    val functionalKeyBackground: Color,
    val functionalKeyPressed: Color,
    val accentKeyBackground: Color,
    val accentKeyPressed: Color,
    val activeModifierBackground: Color,
    val keyText: Color,
    val functionalKeyText: Color,
    val accentKeyText: Color,
    val keyBevel: Color,
    val keyTopHighlight: Color,
    val subLabelText: Color,
    val spaceLabelText: Color,
    val popupBackground: Color,
    val popupBorder: Color,
    val popupText: Color
)

@Composable
fun rememberSamsungKeyboardColors(
    themeMode: KeyboardThemeMode = KeyboardThemeMode.SYSTEM,
    systemDark: Boolean = isSystemInDarkTheme()
): SamsungKeyboardColors {
    val resolvedTheme = when (themeMode) {
        KeyboardThemeMode.SYSTEM -> if (systemDark) KeyboardThemeMode.DARK else KeyboardThemeMode.LIGHT
        else -> themeMode
    }
    return remember(resolvedTheme) {
        when (resolvedTheme) {
            KeyboardThemeMode.AMOLED -> SamsungKeyboardColors(
                keyboardBackground = Color(0xFF000000),
                standardKeyBackground = Color(0xFF1C1E24),
                standardKeyPressed = Color(0xFF343844),
                functionalKeyBackground = Color(0xFF111318),
                functionalKeyPressed = Color(0xFF282B35),
                accentKeyBackground = Color(0xFF3E67D6),
                accentKeyPressed = Color(0xFF5B82EA),
                activeModifierBackground = Color(0xFF5E8BFF),
                keyText = Color(0xFFF5F6FA),
                functionalKeyText = Color(0xFFD2D6E2),
                accentKeyText = Color(0xFFFFFFFF),
                keyBevel = Color(0xFF000000),
                keyTopHighlight = Color(0x18FFFFFF),
                subLabelText = Color(0xFF7D8294),
                spaceLabelText = Color(0xFF7A7F90),
                popupBackground = Color(0xFF2B2E38),
                popupBorder = Color(0xFF4B5060),
                popupText = Color(0xFFFFFFFF)
            )
            KeyboardThemeMode.LIGHT -> SamsungKeyboardColors(
                keyboardBackground = Color(0xFFE2E5EC),
                standardKeyBackground = Color(0xFFFFFFFF),
                standardKeyPressed = Color(0xFFD0D5E0),
                functionalKeyBackground = Color(0xFFCCD1DC),
                functionalKeyPressed = Color(0xFFB3B9C8),
                accentKeyBackground = Color(0xFF2B5CE6),
                accentKeyPressed = Color(0xFF1F47B8),
                activeModifierBackground = Color(0xFF1239A6),
                keyText = Color(0xFF1A1B1E),
                functionalKeyText = Color(0xFF2C2E35),
                accentKeyText = Color(0xFFFFFFFF),
                keyBevel = Color(0xFFB3B8C6),
                keyTopHighlight = Color(0x33FFFFFF),
                subLabelText = Color(0xFF777C8C),
                spaceLabelText = Color(0xFF6C7182),
                popupBackground = Color(0xFFFFFFFF),
                popupBorder = Color(0xFFC5CAD6),
                popupText = Color(0xFF16171A)
            )
            else -> SamsungKeyboardColors(
                keyboardBackground = Color(0xFF15161A),
                standardKeyBackground = Color(0xFF33353D),
                standardKeyPressed = Color(0xFF525563),
                functionalKeyBackground = Color(0xFF24262D),
                functionalKeyPressed = Color(0xFF3F424E),
                accentKeyBackground = Color(0xFF3E67D6),
                accentKeyPressed = Color(0xFF5B82EA),
                activeModifierBackground = Color(0xFF5E8BFF),
                keyText = Color(0xFFF4F5FA),
                functionalKeyText = Color(0xFFD9DCE6),
                accentKeyText = Color(0xFFFFFFFF),
                keyBevel = Color(0xFF0A0B0E),
                keyTopHighlight = Color(0x16FFFFFF),
                subLabelText = Color(0xFF8B8F9F),
                spaceLabelText = Color(0xFF8C90A0),
                popupBackground = Color(0xFF454854),
                popupBorder = Color(0xFF606474),
                popupText = Color(0xFFFFFFFF)
            )
        }
    }
}

private val KeycapCornerShape = RoundedCornerShape(7.dp)
private val PopupCornerShape = RoundedCornerShape(12.dp)
private val TrackpadCornerShape = RoundedCornerShape(12.dp)
private val BannerCornerShape = RoundedCornerShape(10.dp)
private val DockPillShape = RoundedCornerShape(14.dp)
private val DockItemShape = RoundedCornerShape(11.dp)
private val MinimizedBarShape = RoundedCornerShape(2.dp)

private data class KeyId(val row: Int, val col: Int)

private data class KeyLayoutItem(
    val id: KeyId,
    val spec: KeySpec,
    val rect: Rect
)

private class KeyLayoutCache {
    private var cachedMode: KeyboardMode? = null
    private var cachedShiftState: ShiftState? = null
    private var cachedCtrlActive = false
    private var cachedTrackpadShift = false
    private var cachedAltActive = false
    private var cachedUiMovedToTop = false
    private var cachedImeAction = Int.MIN_VALUE
    private var cachedShowSubLabels = false
    private var cachedIsSplit = false
    private var cachedGridWidthPx = -1f
    private var cachedRowHeightPx = -1f
    private var cachedHGapPx = -1f
    private var cachedVGapPx = -1f
    private var cachedSidePadPx = -1f
    private var cachedTopPadPx = -1f
    private var cachedItems: List<KeyLayoutItem> = emptyList()

    fun getOrCompute(
        mode: KeyboardMode,
        shiftState: ShiftState,
        ctrlActive: Boolean,
        trackpadShift: Boolean,
        altActive: Boolean,
        uiMovedToTop: Boolean,
        imeAction: Int,
        showSubLabels: Boolean,
        isSplit: Boolean,
        gridWidthPx: Float,
        rowHeightPx: Float,
        hGapPx: Float,
        vGapPx: Float,
        sidePadPx: Float,
        topPadPx: Float
    ): List<KeyLayoutItem> {
        if (cachedMode == mode &&
            cachedShiftState == shiftState &&
            cachedCtrlActive == ctrlActive &&
            cachedTrackpadShift == trackpadShift &&
            cachedAltActive == altActive &&
            cachedUiMovedToTop == uiMovedToTop &&
            cachedImeAction == imeAction &&
            cachedShowSubLabels == showSubLabels &&
            cachedIsSplit == isSplit &&
            cachedGridWidthPx == gridWidthPx &&
            cachedRowHeightPx == rowHeightPx &&
            cachedHGapPx == hGapPx &&
            cachedVGapPx == vGapPx &&
            cachedSidePadPx == sidePadPx &&
            cachedTopPadPx == topPadPx
        ) {
            return cachedItems
        }

        val rows = when (mode) {
            KeyboardMode.LETTERS -> SamsungLayouts.lettersRows(
                shiftState = shiftState,
                imeAction = imeAction,
                showSubLabels = showSubLabels,
                isSplit = isSplit
            )
            KeyboardMode.SYMBOLS_1 -> SamsungLayouts.symbolsPage1Rows(
                imeAction = imeAction,
                isSplit = isSplit
            )
            KeyboardMode.SYMBOLS_2 -> SamsungLayouts.symbolsPage2Rows(
                ctrlActive = ctrlActive,
                shiftActive = trackpadShift,
                altActive = altActive,
                uiMovedToTop = uiMovedToTop,
                imeAction = imeAction,
                isSplit = isSplit
            )
            KeyboardMode.TRACKPAD,
            KeyboardMode.EMOJI,
            KeyboardMode.CLIPBOARD -> emptyList()
        }

        val items = computeKeyLayoutItems(
            rows = rows,
            mode = mode,
            isSplit = isSplit,
            gridWidthPx = gridWidthPx,
            rowHeightPx = rowHeightPx,
            hGapPx = hGapPx,
            vGapPx = vGapPx,
            sidePadPx = sidePadPx,
            topPadPx = topPadPx
        )

        cachedMode = mode
        cachedShiftState = shiftState
        cachedCtrlActive = ctrlActive
        cachedTrackpadShift = trackpadShift
        cachedAltActive = altActive
        cachedUiMovedToTop = uiMovedToTop
        cachedImeAction = imeAction
        cachedShowSubLabels = showSubLabels
        cachedIsSplit = isSplit
        cachedGridWidthPx = gridWidthPx
        cachedRowHeightPx = rowHeightPx
        cachedHGapPx = hGapPx
        cachedVGapPx = vGapPx
        cachedSidePadPx = sidePadPx
        cachedTopPadPx = topPadPx
        cachedItems = items
        return items
    }
}

private data class KeyPreviewState(
    val text: String,
    val keyRect: Rect,
    val isSecondary: Boolean
)

private data class SwipeDeleteState(
    val deletedWordCount: Int,
    val anchorRect: Rect
)

private class ActiveKeyTouch(
    val pointerId: PointerId,
    var keyId: KeyId,
    var spec: KeySpec,
    var rect: Rect,
    val downPos: Offset,
    val downTime: Long,
    var currentPos: Offset = downPos,
    var isCommitted: Boolean = false,
    var isCancelled: Boolean = false,
    var isSubCharActive: Boolean = false,
    var isPunctuationPopupActive: Boolean = false,
    var punctuationIndex: Int = 0,
    var didChord: Boolean = false,
    var isSpaceSliding: Boolean = false,
    var spaceSlideLastX: Float = downPos.x,
    var spaceLongPressFired: Boolean = false,
    var isBackspaceSwiping: Boolean = false,
    var backspaceSwipeLastX: Float = downPos.x,
    var initialBackspaceCapture: KeyssInputMethodService.BackspaceCapture? = null,
    val swipeDeletedWords: ArrayDeque<String> = ArrayDeque(),
    var longPressJob: Job? = null,
    var repeatJob: Job? = null
)

private fun isCharKey(spec: KeySpec): Boolean =
    spec.action is KeyAction.CommitText && !spec.isSpacebar

private object HapticCache {
    @Volatile
    private var initialized = false
    private var vibrator: Vibrator? = null
    private var hasVibrator = false
    private var hasAmplitudeControl = false

    private val lightNormal = VibrationEffect.createOneShot(8L, 70)
    private val lightTick = VibrationEffect.createOneShot(5L, 50)
    private val lightLong = VibrationEffect.createOneShot(14L, 100)
    private val medNormal = VibrationEffect.createOneShot(14L, 145)
    private val medTick = VibrationEffect.createOneShot(8L, 95)
    private val medLong = VibrationEffect.createOneShot(22L, 175)
    private val strongNormal = VibrationEffect.createOneShot(22L, 230)
    private val strongTick = VibrationEffect.createOneShot(12L, 150)
    private val strongLong = VibrationEffect.createOneShot(32L, 255)

    private val lightNormalDef = VibrationEffect.createOneShot(8L, VibrationEffect.DEFAULT_AMPLITUDE)
    private val lightTickDef = VibrationEffect.createOneShot(5L, VibrationEffect.DEFAULT_AMPLITUDE)
    private val lightLongDef = VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE)
    private val medNormalDef = VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE)
    private val medTickDef = VibrationEffect.createOneShot(8L, VibrationEffect.DEFAULT_AMPLITUDE)
    private val medLongDef = VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE)
    private val strongNormalDef = VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE)
    private val strongTickDef = VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
    private val strongLongDef = VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE)

    private fun ensureInit(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            try {
                val appCtx = context.applicationContext
                val vib: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator = vib
                hasVibrator = vib?.hasVibrator() == true
                hasAmplitudeControl = vib?.hasAmplitudeControl() == true
            } catch (_: Exception) {
                vibrator = null
                hasVibrator = false
            }
            initialized = true
        }
    }

    fun vibrateCustom(
        context: Context,
        strength: VibrationStrength,
        isLongPress: Boolean,
        isTick: Boolean
    ): Boolean {
        ensureInit(context)
        val vib = vibrator
        if (!hasVibrator || vib == null) return false
        val effect = if (hasAmplitudeControl) {
            when (strength) {
                VibrationStrength.LIGHT -> when {
                    isLongPress -> lightLong
                    isTick -> lightTick
                    else -> lightNormal
                }
                VibrationStrength.MEDIUM -> when {
                    isLongPress -> medLong
                    isTick -> medTick
                    else -> medNormal
                }
                VibrationStrength.STRONG -> when {
                    isLongPress -> strongLong
                    isTick -> strongTick
                    else -> strongNormal
                }
                VibrationStrength.SYSTEM -> return false
            }
        } else {
            when (strength) {
                VibrationStrength.LIGHT -> when {
                    isLongPress -> lightLongDef
                    isTick -> lightTickDef
                    else -> lightNormalDef
                }
                VibrationStrength.MEDIUM -> when {
                    isLongPress -> medLongDef
                    isTick -> medTickDef
                    else -> medNormalDef
                }
                VibrationStrength.STRONG -> when {
                    isLongPress -> strongLongDef
                    isTick -> strongTickDef
                    else -> strongNormalDef
                }
                VibrationStrength.SYSTEM -> return false
            }
        }
        return try {
            vib.vibrate(effect)
            true
        } catch (_: Exception) {
            false
        }
    }
}

internal fun performKeyHaptic(
    view: View,
    context: Context,
    config: KeyssConfig = KeyssSettings.config.value,
    isLongPress: Boolean = false,
    isTick: Boolean = false
) {
    if (!config.touchVibrate) return

    if (config.vibrationStrength != VibrationStrength.SYSTEM) {
        if (HapticCache.vibrateCustom(context, config.vibrationStrength, isLongPress, isTick)) {
            return
        }
    }

    val constant = when {
        isLongPress -> HapticFeedbackConstants.LONG_PRESS
        isTick && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 ->
            HapticFeedbackConstants.TEXT_HANDLE_MOVE
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 ->
            HapticFeedbackConstants.KEYBOARD_PRESS
        else -> HapticFeedbackConstants.KEYBOARD_TAP
    }
    view.performHapticFeedback(constant)
}

internal fun playKeyClickSound(
    audioManager: AudioManager?,
    action: KeyAction,
    config: KeyssConfig = KeyssSettings.config.value
) {
    if (!config.touchSound) return
    try {
        val am = audioManager ?: return
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val effect = when (action) {
            is KeyAction.CommitText -> if (action.text == " ") {
                AudioManager.FX_KEYPRESS_SPACEBAR
            } else {
                AudioManager.FX_KEYPRESS_STANDARD
            }
            is KeyAction.Backspace -> AudioManager.FX_KEYPRESS_DELETE
            is KeyAction.Enter -> AudioManager.FX_KEYPRESS_RETURN
            else -> AudioManager.FX_KEYPRESS_STANDARD
        }
        am.playSoundEffect(effect, config.soundVolume.coerceIn(0.1f, 1.0f))
    } catch (_: Exception) {
    }
}

private fun computeKeyLayoutItems(
    rows: List<List<KeySpec>>,
    mode: KeyboardMode,
    isSplit: Boolean,
    gridWidthPx: Float,
    rowHeightPx: Float,
    hGapPx: Float,
    vGapPx: Float,
    sidePadPx: Float,
    topPadPx: Float
): List<KeyLayoutItem> {
    if (gridWidthPx <= 0f || rows.isEmpty()) return emptyList()
    val innerWidth = (gridWidthPx - sidePadPx * 2f).coerceAtLeast(1f)
    val result = ArrayList<KeyLayoutItem>(36)

    rows.forEachIndexed { rowIndex, rowKeys ->
        if (rowKeys.isEmpty()) return@forEachIndexed
        val isIndented = (mode == KeyboardMode.LETTERS && rowIndex == 1 && !isSplit)
        val childCount = if (isIndented) rowKeys.size + 2 else rowKeys.size
        val totalGaps = (childCount - 1).coerceAtLeast(0) * hGapPx
        var totalWeight = if (isIndented) 1.0f else 0f
        rowKeys.forEach { totalWeight += it.weight }
        val unitWidth = ((innerWidth - totalGaps).coerceAtLeast(1f)) / totalWeight

        val rowTop = topPadPx + rowIndex * (rowHeightPx + vGapPx)
        val rowBottom = rowTop + rowHeightPx
        var x = sidePadPx
        if (isIndented) {
            x += 0.5f * unitWidth + hGapPx
        }

        rowKeys.forEachIndexed { colIndex, keySpec ->
            val kw = keySpec.weight * unitWidth
            if (!keySpec.isSplitGap) {
                result.add(
                    KeyLayoutItem(
                        id = KeyId(rowIndex, colIndex),
                        spec = keySpec,
                        rect = Rect(left = x, top = rowTop, right = x + kw, bottom = rowBottom)
                    )
                )
            }
            x += kw + hGapPx
        }
    }
    return result
}

private fun findNearestKey(pos: Offset, items: List<KeyLayoutItem>): KeyLayoutItem? {
    if (items.isEmpty()) return null
    for (item in items) {
        if (item.rect.contains(pos)) return item
    }
    var best: KeyLayoutItem? = null
    var bestDistSq = Float.MAX_VALUE
    for (item in items) {
        val r = item.rect
        val dx = when {
            pos.x < r.left -> r.left - pos.x
            pos.x > r.right -> pos.x - r.right
            else -> 0f
        }
        val dy = when {
            pos.y < r.top -> r.top - pos.y
            pos.y > r.bottom -> pos.y - r.bottom
            else -> 0f
        }
        // Slight vertical preference so hitting the side indent next to A/L snaps to A/L on the same row
        val weightedDy = dy * 1.25f
        val distSq = dx * dx + weightedDy * weightedDy
        if (distSq < bestDistSq) {
            bestDistSq = distSq
            best = item
        }
    }
    return best
}

@Composable
fun SamsungKeyboardScreen(
    onKeyAction: (KeyAction, Boolean, Boolean) -> Unit
) {
    val mode by TrackpadController.mode.collectAsState()
    val isMinimized by TrackpadController.isMinimized.collectAsState()
    val uiMovedToTop by TrackpadController.uiMovedToTop.collectAsState()
    val isTrackpadShiftActive by TrackpadController.isTrackpadShiftActive.collectAsState()
    val imeAction by TrackpadController.imeAction.collectAsState()
    val autoCapsEvent by TrackpadController.autoCapsEvent.collectAsState()
    val wordSuggestions by TrackpadController.wordSuggestions.collectAsState()
    val clipboardEntries by ClipboardManagerStore.entries.collectAsState()
    val quickPasteText by ClipboardManagerStore.quickPasteText.collectAsState()
    val recentEmojis by ClipboardManagerStore.recentEmojis.collectAsState()

    var shiftState by remember { mutableStateOf(ShiftState.OFF) }
    var ctrlActive by remember { mutableStateOf(false) }
    var altActive by remember { mutableStateOf(false) }
    var lastShiftTapTime by remember { mutableLongStateOf(0L) }
    var manualShiftOff by remember { mutableStateOf(false) }
    var shiftSetByAutoCaps by remember { mutableStateOf(false) }

    val view = LocalView.current
    val context = LocalContext.current
    remember(context) {
        KeyssSettings.init(context)
        ClipboardManagerStore.init(context)
        true
    }
    val config by KeyssSettings.config.collectAsState()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val currentOnKeyAction by rememberUpdatedState(onKeyAction)

    val colors = rememberSamsungKeyboardColors(themeMode = config.keyboardTheme)
    val configuration = LocalConfiguration.current
    val isUnfoldedOrWide = configuration.screenWidthDp >= 580
    val effectiveIsSplit = config.splitKeyboard && isUnfoldedOrWide

    val mainRowHeight = when (config.keyboardHeight) {
        KeyboardHeightPreset.COMPACT -> if (isUnfoldedOrWide) 46.dp else 44.dp
        KeyboardHeightPreset.NORMAL -> if (isUnfoldedOrWide) 54.dp else 52.dp
        KeyboardHeightPreset.TALL -> if (isUnfoldedOrWide) 62.dp else 60.dp
    }
    val horizontalGap = if (isUnfoldedOrWide) 5.dp else 4.5.dp
    val verticalGap = if (isUnfoldedOrWide) 8.dp else 7.dp
    val sidePadding = if (isUnfoldedOrWide) 8.dp else 4.dp
    val topPadding = 8.dp
    val bottomPadding = 8.dp
    val totalKeyboardHeight = mainRowHeight * 4 + verticalGap * 3
    val headroomDp = KeyssInputMethodService.KEY_PREVIEW_HEADROOM_DP.dp
    val showTopBar = mode != KeyboardMode.TRACKPAD && (
        config.showUtilityBar ||
            ctrlActive ||
            altActive ||
            (config.wordSuggestions && mode != KeyboardMode.EMOJI && mode != KeyboardMode.CLIPBOARD)
        )
    val topBarHeightDp = 40.dp

    val rowHeightPx = with(density) { mainRowHeight.toPx() }
    val hGapPx = with(density) { horizontalGap.toPx() }
    val vGapPx = with(density) { verticalGap.toPx() }
    val sidePadPx = with(density) { sidePadding.toPx() }
    val topPadPx = with(density) { topPadding.toPx() }
    val headroomPx = with(density) { headroomDp.toPx() }
    val topBarHeightPx = with(density) { topBarHeightDp.toPx() }
    val spaceSlideThresholdPx = with(density) { 16.dp.toPx() }
    val spaceSlideStepPx = with(density) { 13.dp.toPx() }
    val backspaceSwipeThresholdPx = with(density) { 18.dp.toPx() }
    val backspaceSwipeStepPx = with(density) { 16.dp.toPx() }
    val repeatCancelDistPx = with(density) { 48.dp.toPx() }
    val abortDragYThresholdPx = with(density) { -42.dp.toPx() }
    val verticalCancelTrackpadPx = with(density) { 24.dp.toPx() }

    val layoutCache = remember { KeyLayoutCache() }
    val activeTouches = remember { LinkedHashMap<PointerId, ActiveKeyTouch>() }
    val physicallyPressedKeys = remember { mutableStateMapOf<KeyId, Boolean>() }
    val fadingPressedKeys = remember { mutableStateMapOf<KeyId, Long>() }
    val fadeJobs = remember { HashMap<KeyId, Job>() }
    var activePreview by remember { mutableStateOf<KeyPreviewState?>(null) }
    var activePunctuationPopup by remember { mutableStateOf<PunctuationPopupState?>(null) }
    var swipeDeleteBadge by remember { mutableStateOf<SwipeDeleteState?>(null) }
    var previewHideJob by remember { mutableStateOf<Job?>(null) }
    var isSpacebarSlidingUi by remember { mutableStateOf(false) }
    var gridSize by remember { mutableStateOf(IntSize.Zero) }

    // Auto-expire fresh quick-paste pill after its 2-minute TTL (handles re-copied identical text too)
    LaunchedEffect(quickPasteText) {
        while (quickPasteText != null) {
            val remaining = ClipboardManagerStore.remainingQuickPasteTtlMs()
            if (remaining <= 0L) {
                ClipboardManagerStore.getValidQuickPaste()
                break
            }
            delay(remaining + 50L)
            if (ClipboardManagerStore.getValidQuickPaste() == null) break
        }
    }

    LaunchedEffect(mode, isMinimized, rowHeightPx, effectiveIsSplit) {
        TrackpadController.updateCursorAndOverlayState()
        // Clear any lingering key touches/popups on mode, minimize, or fold/unfold transitions
        activeTouches.values.forEach {
            it.longPressJob?.cancel()
            it.repeatJob?.cancel()
        }
        activeTouches.clear()
        physicallyPressedKeys.clear()
        previewHideJob?.cancel()
        activePreview = null
        activePunctuationPopup = null
        swipeDeleteBadge = null
        isSpacebarSlidingUi = false
    }

    fun isShiftFingerHeld(): Boolean =
        activeTouches.values.any { it.spec.action is KeyAction.Shift }

    fun isCtrlFingerHeld(): Boolean =
        activeTouches.values.any { it.spec.action is KeyAction.ToggleCtrl }

    fun isAltFingerHeld(): Boolean =
        activeTouches.values.any { it.spec.action is KeyAction.ToggleAlt }

    // Apply editor-requested auto-capitalization (only in prose fields that set CAP_* flags)
    LaunchedEffect(autoCapsEvent, config.autoCapitalization) {
        if (!config.autoCapitalization) {
            if (shiftSetByAutoCaps && shiftState == ShiftState.ON && !isShiftFingerHeld()) {
                shiftState = ShiftState.OFF
                shiftSetByAutoCaps = false
            }
            return@LaunchedEffect
        }
        val shouldCap = autoCapsEvent.first
        if (mode == KeyboardMode.LETTERS && shiftState != ShiftState.CAPS_LOCK) {
            if (shouldCap) {
                if (!manualShiftOff && shiftState == ShiftState.OFF) {
                    shiftState = ShiftState.ON
                    shiftSetByAutoCaps = true
                }
            } else {
                manualShiftOff = false
                if (shiftSetByAutoCaps && shiftState == ShiftState.ON && !isShiftFingerHeld()) {
                    shiftState = ShiftState.OFF
                    shiftSetByAutoCaps = false
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeTouches.values.forEach {
                it.longPressJob?.cancel()
                it.repeatJob?.cancel()
            }
            activeTouches.clear()
            fadeJobs.values.forEach { it.cancel() }
            fadeJobs.clear()
            previewHideJob?.cancel()
        }
    }

    fun getLiveLayoutItems(gridWidthPx: Float): List<KeyLayoutItem> {
        val liveCfg = KeyssSettings.config.value
        val liveSplit = liveCfg.splitKeyboard && isUnfoldedOrWide
        return layoutCache.getOrCompute(
            mode = TrackpadController.mode.value,
            shiftState = shiftState,
            ctrlActive = ctrlActive,
            trackpadShift = TrackpadController.isTrackpadShiftActive.value,
            altActive = altActive,
            uiMovedToTop = TrackpadController.uiMovedToTop.value,
            imeAction = TrackpadController.imeAction.value,
            showSubLabels = liveCfg.showSecondarySymbols,
            isSplit = liveSplit,
            gridWidthPx = gridWidthPx,
            rowHeightPx = rowHeightPx,
            hGapPx = hGapPx,
            vGapPx = vGapPx,
            sidePadPx = sidePadPx,
            topPadPx = topPadPx
        )
    }

    fun syncPhysicallyPressed() {
        val liveIds = HashSet<KeyId>(activeTouches.size)
        activeTouches.values.forEach { t ->
            if (!t.isCancelled) liveIds.add(t.keyId)
        }
        val toRemove = physicallyPressedKeys.keys.filter { it !in liveIds }
        toRemove.forEach { physicallyPressedKeys.remove(it) }
        liveIds.forEach { physicallyPressedKeys[it] = true }
    }

    fun triggerReleaseGlow(keyId: KeyId) {
        fadeJobs[keyId]?.cancel()
        fadingPressedKeys[keyId] = System.currentTimeMillis()
        fadeJobs[keyId] = scope.launch {
            delay(65L)
            fadingPressedKeys.remove(keyId)
            fadeJobs.remove(keyId)
        }
    }

    fun showPreview(text: String, rect: Rect, isSecondary: Boolean) {
        val liveConfig = KeyssSettings.config.value
        if (!liveConfig.keyPreviewPopup && !isSecondary) return
        previewHideJob?.cancel()
        activePreview = KeyPreviewState(text = text, keyRect = rect, isSecondary = isSecondary)
    }

    fun schedulePreviewHide() {
        val otherChar = activeTouches.values.lastOrNull {
            isCharKey(it.spec) && !it.isCommitted && !it.isCancelled
        }
        if (otherChar != null) {
            val label = if (otherChar.isSubCharActive && otherChar.spec.subLabel != null) {
                otherChar.spec.subLabel!!
            } else {
                otherChar.spec.label
            }
            showPreview(label, otherChar.rect, otherChar.isSubCharActive)
            return
        }
        previewHideJob?.cancel()
        previewHideJob = scope.launch {
            delay(50L)
            if (activeTouches.values.none { isCharKey(it.spec) && !it.isCommitted && !it.isCancelled }) {
                activePreview = null
            }
        }
    }

    fun markHeldModifiersChording() {
        activeTouches.values.forEach { t ->
            if (t.spec.action is KeyAction.Shift ||
                t.spec.action is KeyAction.ToggleCtrl ||
                t.spec.action is KeyAction.ToggleAlt
            ) {
                t.didChord = true
            }
        }
    }

    fun dispatchNonModifierAction(action: KeyAction) {
        when (action) {
            is KeyAction.ToggleShiftModifier -> {
                TrackpadController.toggleTrackpadShift()
            }
            is KeyAction.ToggleMoveUiToTop -> {
                TrackpadController.toggleMoveUiToTop()
            }
            is KeyAction.OpenTrackpad -> {
                TrackpadController.setMinimized(false)
                TrackpadController.setMode(KeyboardMode.TRACKPAD)
            }
            is KeyAction.OpenEmoji -> {
                TrackpadController.setMode(KeyboardMode.EMOJI)
            }
            is KeyAction.OpenClipboard -> {
                ClipboardManagerStore.syncFromSystemClipboard(context, markAsFreshQuickPaste = false)
                TrackpadController.setMode(KeyboardMode.CLIPBOARD)
            }
            is KeyAction.NoOp -> Unit
            is KeyAction.SwitchMode -> {
                TrackpadController.setMode(action.mode)
            }
            is KeyAction.CommitText -> {
                manualShiftOff = false
                markHeldModifiersChording()
                currentOnKeyAction(action, ctrlActive, altActive)
                if (TrackpadController.mode.value == KeyboardMode.LETTERS &&
                    shiftState == ShiftState.ON &&
                    !isShiftFingerHeld()
                ) {
                    shiftState = ShiftState.OFF
                    shiftSetByAutoCaps = false
                }
                if (ctrlActive && !isCtrlFingerHeld()) ctrlActive = false
                if (altActive && !isAltFingerHeld()) altActive = false
            }
            else -> {
                if (action is KeyAction.Backspace || action is KeyAction.Enter) {
                    manualShiftOff = false
                }
                markHeldModifiersChording()
                currentOnKeyAction(action, ctrlActive, altActive)
                if (ctrlActive && !isCtrlFingerHeld()) ctrlActive = false
                if (altActive && !isAltFingerHeld()) altActive = false
            }
        }
    }

    fun commitCharTouch(touch: ActiveKeyTouch) {
        if (touch.isCommitted || touch.isCancelled) return
        touch.isCommitted = true
        touch.longPressJob?.cancel()
        val actionToDispatch = if (touch.isSubCharActive && touch.spec.subLabel != null) {
            KeyAction.CommitText(touch.spec.subLabel!!)
        } else {
            touch.spec.action
        }
        dispatchNonModifierAction(actionToDispatch)
    }

    fun rolloverCommitEarlierChars(excludeId: PointerId?) {
        val pending = activeTouches.values
            .filter {
                it.pointerId != excludeId &&
                    isCharKey(it.spec) &&
                    !it.isCommitted &&
                    !it.isCancelled &&
                    !it.isPunctuationPopupActive
            }
            .sortedBy { it.downTime }
        pending.forEach { commitCharTouch(it) }
    }

    fun startCharLongPressTimer(touch: ActiveKeyTouch) {
        touch.longPressJob?.cancel()
        val liveConfig = KeyssSettings.config.value

        // 1) Long-press punctuation popup strip on "."
        val popupChars = touch.spec.popupChars
        if (popupChars != null && popupChars.isNotEmpty()) {
            touch.longPressJob = scope.launch {
                delay(liveConfig.longPressDelayMs.toLong())
                if (isActive && !touch.isCommitted && !touch.isCancelled && activeTouches[touch.pointerId] === touch) {
                    touch.isPunctuationPopupActive = true
                    previewHideJob?.cancel()
                    activePreview = null
                    val startIdx = computePunctuationSelectedIndex(
                        fingerX = touch.currentPos.x,
                        keyRect = touch.rect,
                        charsCount = popupChars.size,
                        containerWidthPx = gridSize.width.toFloat().coerceAtLeast(1f),
                        densityPx = density.density
                    )
                    touch.punctuationIndex = startIdx
                    performKeyHaptic(view, context, KeyssSettings.config.value, isLongPress = true)
                    activePunctuationPopup = PunctuationPopupState(
                        chars = popupChars,
                        selectedIndex = startIdx,
                        keyRect = touch.rect
                    )
                }
            }
            return
        }

        // 2) Long-press on "," to open Emoji picker
        val lpAction = touch.spec.longPressAction
        if (lpAction != null) {
            touch.longPressJob = scope.launch {
                delay(liveConfig.longPressDelayMs.toLong())
                if (isActive && !touch.isCommitted && !touch.isCancelled && activeTouches[touch.pointerId] === touch) {
                    touch.isCommitted = true
                    previewHideJob?.cancel()
                    activePreview = null
                    performKeyHaptic(view, context, KeyssSettings.config.value, isLongPress = true)
                    dispatchNonModifierAction(lpAction)
                }
            }
            return
        }

        // 3) Standard secondary symbol long-press (1-0, @#$...)
        if (!liveConfig.showSecondarySymbols) return
        val sub = touch.spec.subLabel ?: return
        touch.longPressJob = scope.launch {
            delay(liveConfig.longPressDelayMs.toLong())
            if (isActive && !touch.isCommitted && !touch.isCancelled && activeTouches[touch.pointerId] === touch) {
                touch.isSubCharActive = true
                performKeyHaptic(view, context, KeyssSettings.config.value, isLongPress = true)
                showPreview(sub, touch.rect, isSecondary = true)
            }
        }
    }

    val rows = remember(
        mode,
        shiftState,
        ctrlActive,
        isTrackpadShiftActive,
        altActive,
        uiMovedToTop,
        imeAction,
        config.showSecondarySymbols,
        effectiveIsSplit
    ) {
        when (mode) {
            KeyboardMode.LETTERS -> SamsungLayouts.lettersRows(
                shiftState = shiftState,
                imeAction = imeAction,
                showSubLabels = config.showSecondarySymbols,
                isSplit = effectiveIsSplit
            )
            KeyboardMode.SYMBOLS_1 -> SamsungLayouts.symbolsPage1Rows(
                imeAction = imeAction,
                isSplit = effectiveIsSplit
            )
            KeyboardMode.SYMBOLS_2 -> SamsungLayouts.symbolsPage2Rows(
                ctrlActive = ctrlActive,
                shiftActive = isTrackpadShiftActive,
                altActive = altActive,
                uiMovedToTop = uiMovedToTop,
                imeAction = imeAction,
                isSplit = effectiveIsSplit
            )
            KeyboardMode.TRACKPAD,
            KeyboardMode.EMOJI,
            KeyboardMode.CLIPBOARD -> emptyList()
        }
    }

    if (isMinimized) {
        // Minimized full-width thin line button at the bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.keyboardBackground)
                .navigationBarsPadding()
                .clickable {
                    performKeyHaptic(view, context, KeyssSettings.config.value)
                    TrackpadController.setMinimized(false)
                }
                .padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(MinimizedBarShape)
                    .background(colors.functionalKeyText.copy(alpha = 0.65f))
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Visible keyboard chassis positioned below the transparent key-preview headroom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = headroomDp)
                .onGloballyPositioned { coords ->
                    val topY = coords.positionOnScreen().y.toInt()
                    if (topY > 0) {
                        TrackpadController.keyboardTopY = topY
                    }
                }
                .background(colors.keyboardBackground)
                .navigationBarsPadding()
        ) {
            if (mode == KeyboardMode.TRACKPAD) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = sidePadding,
                            end = sidePadding,
                            top = topPadding,
                            bottom = bottomPadding
                        )
                ) {
                    TrackpadModeView(
                        colors = colors,
                        totalHeight = totalKeyboardHeight,
                        uiMovedToTop = uiMovedToTop,
                        showQuickDock = config.trackpadQuickDock,
                        audioManager = audioManager,
                        onSwitchToAbc = { TrackpadController.setMode(KeyboardMode.LETTERS) },
                        onOpenSettings = { TrackpadController.openSettings(context) },
                        onHideKeyboard = {
                            TrackpadController.setKeyboardLocked(false)
                            TrackpadController.setMinimized(false)
                            TrackpadController.setMode(KeyboardMode.LETTERS)
                            currentOnKeyAction(KeyAction.HideKeyboard, false, false)
                        },
                        onToggleMoveUiToTop = {
                            TrackpadController.toggleMoveUiToTop()
                        },
                        onMinimizeKeyboard = {
                            TrackpadController.setMinimized(true)
                        },
                        onQuickAction = { action ->
                            currentOnKeyAction(action, false, false)
                        }
                    )
                }
            } else {
                if (showTopBar) {
                    TopUtilityAndSuggestionBar(
                        mode = mode,
                        suggestions = wordSuggestions,
                        showSuggestions = config.wordSuggestions,
                        showUtilityBar = config.showUtilityBar,
                        quickPasteText = if (quickPasteText != null) ClipboardManagerStore.getValidQuickPaste() else null,
                        ctrlActive = ctrlActive,
                        altActive = altActive,
                        height = topBarHeightDp,
                        colors = colors,
                        onSelectSuggestion = { word ->
                            rolloverCommitEarlierChars(excludeId = null)
                            previewHideJob?.cancel()
                            activePreview = null
                            val liveCfg = KeyssSettings.config.value
                            performKeyHaptic(view, context, liveCfg)
                            playKeyClickSound(audioManager, KeyAction.CommitText(" "), liveCfg)
                            if (shiftState == ShiftState.ON && !isShiftFingerHeld()) {
                                shiftState = ShiftState.OFF
                                shiftSetByAutoCaps = false
                            }
                            manualShiftOff = false
                            TrackpadController.acceptSuggestion(word)
                        },
                        onQuickPaste = { text ->
                            val liveCfg = KeyssSettings.config.value
                            performKeyHaptic(view, context, liveCfg)
                            playKeyClickSound(audioManager, KeyAction.CommitText(" "), liveCfg)
                            TrackpadController.commitDirectText(text)
                            ClipboardManagerStore.dismissQuickPaste()
                        },
                        onDismissQuickPaste = {
                            ClipboardManagerStore.dismissQuickPaste()
                        },
                        onClearCtrl = {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            ctrlActive = false
                        },
                        onClearAlt = {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            altActive = false
                        },
                        onEditCommand = { cmd ->
                            val liveCfg = KeyssSettings.config.value
                            performKeyHaptic(view, context, liveCfg)
                            playKeyClickSound(audioManager, KeyAction.CommitText(" "), liveCfg)
                            currentOnKeyAction(KeyAction.EditCommand(cmd), false, false)
                        },
                        onToggleClipboard = {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            if (mode == KeyboardMode.CLIPBOARD) {
                                TrackpadController.setMode(KeyboardMode.LETTERS)
                            } else {
                                ClipboardManagerStore.syncFromSystemClipboard(context, markAsFreshQuickPaste = false)
                                TrackpadController.setMode(KeyboardMode.CLIPBOARD)
                            }
                        },
                        onToggleEmoji = {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            if (mode == KeyboardMode.EMOJI) {
                                TrackpadController.setMode(KeyboardMode.LETTERS)
                            } else {
                                TrackpadController.setMode(KeyboardMode.EMOJI)
                            }
                        },
                        onOpenSettings = {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            TrackpadController.openSettings(context)
                        }
                    )
                }

                if (mode == KeyboardMode.EMOJI) {
                    EmojiPanelView(
                        totalHeight = totalKeyboardHeight + topPadding + bottomPadding,
                        isWide = isUnfoldedOrWide,
                        recentEmojis = recentEmojis,
                        colors = colors,
                        onEmojiSelected = { emoji ->
                            val liveCfg = KeyssSettings.config.value
                            performKeyHaptic(view, context, liveCfg)
                            playKeyClickSound(audioManager, KeyAction.CommitText(" "), liveCfg)
                            ClipboardManagerStore.recordEmojiUsed(context, emoji)
                            TrackpadController.commitDirectText(emoji)
                        },
                        onBackspace = {
                            val liveCfg = KeyssSettings.config.value
                            performKeyHaptic(view, context, liveCfg)
                            playKeyClickSound(audioManager, KeyAction.Backspace, liveCfg)
                            currentOnKeyAction(KeyAction.Backspace, false, false)
                        },
                        onBackToAbc = {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            TrackpadController.setMode(KeyboardMode.LETTERS)
                        }
                    )
                } else if (mode == KeyboardMode.CLIPBOARD) {
                    ClipboardPanelView(
                        totalHeight = totalKeyboardHeight + topPadding + bottomPadding,
                        isWide = isUnfoldedOrWide,
                        entries = clipboardEntries,
                        colors = colors,
                        onPasteEntry = { text ->
                            val liveCfg = KeyssSettings.config.value
                            performKeyHaptic(view, context, liveCfg)
                            playKeyClickSound(audioManager, KeyAction.CommitText(" "), liveCfg)
                            TrackpadController.commitDirectText(text)
                            ClipboardManagerStore.dismissQuickPaste()
                        },
                        onTogglePin = { id ->
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            ClipboardManagerStore.togglePin(id)
                        },
                        onDeleteEntry = { id ->
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            ClipboardManagerStore.deleteEntry(id)
                        },
                        onClearUnpinned = {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            ClipboardManagerStore.clearUnpinned()
                        },
                        onBackToAbc = {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            TrackpadController.setMode(KeyboardMode.LETTERS)
                        }
                    )
                } else {
                // Unified zero-dead-zone multi-touch keyboard surface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalKeyboardHeight + topPadding + bottomPadding)
                        .onSizeChanged { gridSize = it }
                        .pointerInput(rowHeightPx, hGapPx, vGapPx, sidePadPx, topPadPx, effectiveIsSplit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val presentIds = HashSet<PointerId>(event.changes.size)

                                    for (change in event.changes) {
                                        presentIds.add(change.id)
                                        val isDown = change.pressed && !change.previousPressed
                                        val isUp = !change.pressed && change.previousPressed
                                        val isMove = change.pressed && change.previousPressed

                                        if (isDown) {
                                            // 1) Rollover-commit any earlier held character key BEFORE looking up the new key
                                            //    so one-shot Shift turns off synchronously before the next letter is read.
                                            rolloverCommitEarlierChars(excludeId = change.id)

                                            val layoutItems = getLiveLayoutItems(size.width.toFloat())
                                            val hit = findNearestKey(change.position, layoutItems)
                                            if (hit != null) {
                                                val now = System.currentTimeMillis()
                                                val touch = ActiveKeyTouch(
                                                    pointerId = change.id,
                                                    keyId = hit.id,
                                                    spec = hit.spec,
                                                    rect = hit.rect,
                                                    downPos = change.position,
                                                    downTime = now
                                                )
                                                activeTouches[change.id] = touch
                                                syncPhysicallyPressed()

                                                val liveCfg = KeyssSettings.config.value
                                                performKeyHaptic(view, context, liveCfg)
                                                playKeyClickSound(audioManager, hit.spec.action, liveCfg)

                                                when {
                                                    isCharKey(hit.spec) -> {
                                                        showPreview(hit.spec.label, hit.rect, isSecondary = false)
                                                        startCharLongPressTimer(touch)
                                                    }
                                                    hit.spec.isSpacebar -> {
                                                        if (hit.spec.longPressAction != null) {
                                                            touch.longPressJob = scope.launch {
                                                                delay(KeyssSettings.config.value.trackpadHoldDelayMs.toLong())
                                                                if (isActive &&
                                                                    !touch.isSpaceSliding &&
                                                                    !touch.isCancelled &&
                                                                    activeTouches[touch.pointerId] === touch
                                                                ) {
                                                                    touch.spaceLongPressFired = true
                                                                    touch.isCommitted = true
                                                                    performKeyHaptic(view, context, KeyssSettings.config.value, isLongPress = true)
                                                                    dispatchNonModifierAction(hit.spec.longPressAction)
                                                                }
                                                            }
                                                        }
                                                    }
                                                    hit.spec.action is KeyAction.Shift -> {
                                                        shiftSetByAutoCaps = false
                                                        shiftState = when (shiftState) {
                                                            ShiftState.OFF -> {
                                                                manualShiftOff = false
                                                                ShiftState.ON
                                                            }
                                                            ShiftState.ON -> {
                                                                if (now - lastShiftTapTime < 350L) {
                                                                    manualShiftOff = false
                                                                    ShiftState.CAPS_LOCK
                                                                } else {
                                                                    manualShiftOff = true
                                                                    ShiftState.OFF
                                                                }
                                                            }
                                                            ShiftState.CAPS_LOCK -> {
                                                                manualShiftOff = true
                                                                ShiftState.OFF
                                                            }
                                                        }
                                                        lastShiftTapTime = now
                                                    }
                                                    hit.spec.action is KeyAction.ToggleCtrl -> {
                                                        ctrlActive = !ctrlActive
                                                        currentOnKeyAction(hit.spec.action, ctrlActive, altActive)
                                                    }
                                                    hit.spec.action is KeyAction.ToggleAlt -> {
                                                        altActive = !altActive
                                                        currentOnKeyAction(hit.spec.action, ctrlActive, altActive)
                                                    }
                                                    hit.spec.action is KeyAction.HideKeyboard -> {
                                                        // Triggered on UP to prevent accidental dismissal
                                                    }
                                                    else -> {
                                                        if (hit.spec.action is KeyAction.Backspace &&
                                                            liveCfg.swipeBackspaceWordDelete &&
                                                            !ctrlActive &&
                                                            !altActive
                                                        ) {
                                                            manualShiftOff = false
                                                            markHeldModifiersChording()
                                                            touch.initialBackspaceCapture = TrackpadController.backspaceOneAndCapture()
                                                        } else {
                                                            dispatchNonModifierAction(hit.spec.action)
                                                        }
                                                        if (hit.spec.isRepeatable) {
                                                            touch.repeatJob = scope.launch {
                                                                delay(360L)
                                                                var repeats = 0
                                                                while (isActive &&
                                                                    !touch.isBackspaceSwiping &&
                                                                    activeTouches[touch.pointerId] === touch
                                                                ) {
                                                                    touch.initialBackspaceCapture = null
                                                                    repeats++
                                                                    val repeatCfg = KeyssSettings.config.value
                                                                    performKeyHaptic(view, context, repeatCfg)
                                                                    playKeyClickSound(audioManager, hit.spec.action, repeatCfg)
                                                                    dispatchNonModifierAction(hit.spec.action)
                                                                    val interval = if (hit.spec.action is KeyAction.Backspace && repeats >= 12) {
                                                                        30L
                                                                    } else {
                                                                        52L
                                                                    }
                                                                    delay(interval)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            change.consume()
                                        } else if (isMove) {
                                            val touch = activeTouches[change.id]
                                            if (touch != null) {
                                                touch.currentPos = change.position
                                                if (touch.spec.action is KeyAction.Backspace &&
                                                    KeyssSettings.config.value.swipeBackspaceWordDelete
                                                ) {
                                                    val totalDx = change.position.x - touch.downPos.x
                                                    val totalDy = change.position.y - touch.downPos.y
                                                    if (!touch.isBackspaceSwiping) {
                                                        if (abs(totalDy) > repeatCancelDistPx) {
                                                            touch.repeatJob?.cancel()
                                                        }
                                                        if (totalDx < -backspaceSwipeThresholdPx) {
                                                            touch.repeatJob?.cancel()
                                                            touch.isBackspaceSwiping = true
                                                            touch.backspaceSwipeLastX = change.position.x
                                                            val initialCap = touch.initialBackspaceCapture
                                                            touch.initialBackspaceCapture = null
                                                            val firstWordDeleted: String? = when {
                                                                initialCap != null &&
                                                                    initialCap.completedWholeWord &&
                                                                    !initialCap.deletedText.isNullOrEmpty() -> initialCap.deletedText
                                                                else -> {
                                                                    val rest = TrackpadController.deletePreviousWord()
                                                                    val initText = initialCap?.deletedText
                                                                    when {
                                                                        rest != null && initText != null -> rest + initText
                                                                        rest != null -> rest
                                                                        initText != null -> initText
                                                                        else -> null
                                                                    }
                                                                }
                                                            }
                                                            if (firstWordDeleted != null) {
                                                                touch.swipeDeletedWords.addLast(firstWordDeleted)
                                                                performKeyHaptic(view, context, KeyssSettings.config.value, isTick = true)
                                                                swipeDeleteBadge = SwipeDeleteState(
                                                                    deletedWordCount = touch.swipeDeletedWords.size,
                                                                    anchorRect = touch.rect
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        var delta = change.position.x - touch.backspaceSwipeLastX
                                                        while (delta <= -backspaceSwipeStepPx) {
                                                            val deleted = TrackpadController.deletePreviousWord()
                                                            if (deleted != null) {
                                                                touch.swipeDeletedWords.addLast(deleted)
                                                                performKeyHaptic(view, context, KeyssSettings.config.value, isTick = true)
                                                                swipeDeleteBadge = SwipeDeleteState(
                                                                    deletedWordCount = touch.swipeDeletedWords.size,
                                                                    anchorRect = touch.rect
                                                                )
                                                            }
                                                            touch.backspaceSwipeLastX -= backspaceSwipeStepPx
                                                            delta = change.position.x - touch.backspaceSwipeLastX
                                                        }
                                                        while (delta >= backspaceSwipeStepPx) {
                                                            if (touch.swipeDeletedWords.isNotEmpty()) {
                                                                val restored = touch.swipeDeletedWords.removeLast()
                                                                if (restored.isNotEmpty()) {
                                                                    TrackpadController.commitDirectText(restored)
                                                                }
                                                                performKeyHaptic(view, context, KeyssSettings.config.value, isTick = true)
                                                                swipeDeleteBadge = if (touch.swipeDeletedWords.isNotEmpty()) {
                                                                    SwipeDeleteState(
                                                                        deletedWordCount = touch.swipeDeletedWords.size,
                                                                        anchorRect = touch.rect
                                                                    )
                                                                } else {
                                                                    null
                                                                }
                                                            }
                                                            touch.backspaceSwipeLastX += backspaceSwipeStepPx
                                                            delta = change.position.x - touch.backspaceSwipeLastX
                                                        }
                                                    }
                                                } else if (touch.isPunctuationPopupActive) {
                                                    val chars = touch.spec.popupChars
                                                    if (chars != null && chars.isNotEmpty()) {
                                                        val newIdx = computePunctuationSelectedIndex(
                                                            fingerX = change.position.x,
                                                            keyRect = touch.rect,
                                                            charsCount = chars.size,
                                                            containerWidthPx = size.width.toFloat(),
                                                            densityPx = density.density
                                                        )
                                                        if (newIdx != touch.punctuationIndex) {
                                                            touch.punctuationIndex = newIdx
                                                            performKeyHaptic(view, context, KeyssSettings.config.value, isTick = true)
                                                            activePunctuationPopup = PunctuationPopupState(
                                                                chars = chars,
                                                                selectedIndex = newIdx,
                                                                keyRect = touch.rect
                                                            )
                                                        }
                                                    }
                                                } else if (touch.spec.isSpacebar) {
                                                    if (!touch.spaceLongPressFired) {
                                                        val totalDx = change.position.x - touch.downPos.x
                                                        val totalDy = change.position.y - touch.downPos.y
                                                        if (!touch.isSpaceSliding) {
                                                            if (KeyssSettings.config.value.spacebarCursorSlide &&
                                                                abs(totalDx) > spaceSlideThresholdPx
                                                            ) {
                                                                touch.longPressJob?.cancel()
                                                                touch.isSpaceSliding = true
                                                                touch.spaceSlideLastX = change.position.x
                                                                isSpacebarSlidingUi = true
                                                                val firstDir = if (totalDx > 0f) {
                                                                    KeyEvent.KEYCODE_DPAD_RIGHT
                                                                } else {
                                                                    KeyEvent.KEYCODE_DPAD_LEFT
                                                                }
                                                                currentOnKeyAction(
                                                                    KeyAction.SendKeyEvent(firstDir),
                                                                    ctrlActive,
                                                                    altActive
                                                                )
                                                                performKeyHaptic(view, context, KeyssSettings.config.value, isTick = true)
                                                            } else if (abs(totalDy) > verticalCancelTrackpadPx) {
                                                                touch.longPressJob?.cancel()
                                                            }
                                                        }
                                                        if (touch.isSpaceSliding) {
                                                            var delta = change.position.x - touch.spaceSlideLastX
                                                            while (delta >= spaceSlideStepPx) {
                                                                currentOnKeyAction(
                                                                    KeyAction.SendKeyEvent(KeyEvent.KEYCODE_DPAD_RIGHT),
                                                                    ctrlActive,
                                                                    altActive
                                                                )
                                                                performKeyHaptic(view, context, KeyssSettings.config.value, isTick = true)
                                                                touch.spaceSlideLastX += spaceSlideStepPx
                                                                delta = change.position.x - touch.spaceSlideLastX
                                                            }
                                                            while (delta <= -spaceSlideStepPx) {
                                                                currentOnKeyAction(
                                                                    KeyAction.SendKeyEvent(KeyEvent.KEYCODE_DPAD_LEFT),
                                                                    ctrlActive,
                                                                    altActive
                                                                )
                                                                performKeyHaptic(view, context, KeyssSettings.config.value, isTick = true)
                                                                touch.spaceSlideLastX -= spaceSlideStepPx
                                                                delta = change.position.x - touch.spaceSlideLastX
                                                            }
                                                        }
                                                    }
                                                } else if (isCharKey(touch.spec) && !touch.isCommitted) {
                                                    if (change.position.y < abortDragYThresholdPx) {
                                                        if (!touch.isCancelled) {
                                                            touch.isCancelled = true
                                                            touch.longPressJob?.cancel()
                                                            syncPhysicallyPressed()
                                                            schedulePreviewHide()
                                                        }
                                                    } else {
                                                        if (touch.isCancelled && change.position.y >= abortDragYThresholdPx * 0.5f) {
                                                            touch.isCancelled = false
                                                            syncPhysicallyPressed()
                                                            showPreview(touch.spec.label, touch.rect, touch.isSubCharActive)
                                                        }
                                                        if (!touch.isCancelled) {
                                                            val layoutItems = getLiveLayoutItems(size.width.toFloat())
                                                            val insideHit = layoutItems.firstOrNull {
                                                                it.rect.contains(change.position)
                                                            }
                                                            if (insideHit != null &&
                                                                insideHit.id != touch.keyId &&
                                                                isCharKey(insideHit.spec)
                                                            ) {
                                                                touch.longPressJob?.cancel()
                                                                touch.isSubCharActive = false
                                                                touch.keyId = insideHit.id
                                                                touch.spec = insideHit.spec
                                                                touch.rect = insideHit.rect
                                                                syncPhysicallyPressed()
                                                                showPreview(insideHit.spec.label, insideHit.rect, isSecondary = false)
                                                                startCharLongPressTimer(touch)
                                                            }
                                                        }
                                                    }
                                                } else if (touch.spec.isRepeatable) {
                                                    val drift = hypot(
                                                        change.position.x - touch.downPos.x,
                                                        change.position.y - touch.downPos.y
                                                    )
                                                    if (drift > repeatCancelDistPx) {
                                                        touch.repeatJob?.cancel()
                                                    }
                                                }
                                                change.consume()
                                            }
                                        } else if (isUp) {
                                            val touch = activeTouches.remove(change.id)
                                            if (touch != null) {
                                                touch.longPressJob?.cancel()
                                                touch.repeatJob?.cancel()
                                                syncPhysicallyPressed()
                                                if (!touch.isCancelled) {
                                                    triggerReleaseGlow(touch.keyId)
                                                }

                                                when {
                                                    touch.isBackspaceSwiping -> {
                                                        swipeDeleteBadge = null
                                                    }
                                                    touch.isPunctuationPopupActive -> {
                                                        val chars = touch.spec.popupChars
                                                        activePunctuationPopup = null
                                                        if (chars != null && chars.isNotEmpty()) {
                                                            val chosen = chars[touch.punctuationIndex.coerceIn(0, chars.lastIndex)]
                                                            dispatchNonModifierAction(KeyAction.CommitText(chosen))
                                                        }
                                                    }
                                                    touch.spec.isSpacebar -> {
                                                        if (touch.isSpaceSliding) {
                                                            isSpacebarSlidingUi = false
                                                        } else if (!touch.spaceLongPressFired && !touch.isCommitted && !touch.isCancelled) {
                                                            dispatchNonModifierAction(touch.spec.action)
                                                        }
                                                    }
                                                    isCharKey(touch.spec) -> {
                                                        if (!touch.isCommitted && !touch.isCancelled) {
                                                            commitCharTouch(touch)
                                                        }
                                                        schedulePreviewHide()
                                                    }
                                                    touch.spec.action is KeyAction.Shift -> {
                                                        if (touch.didChord && shiftState == ShiftState.ON) {
                                                            shiftState = ShiftState.OFF
                                                        }
                                                    }
                                                    touch.spec.action is KeyAction.ToggleCtrl -> {
                                                        if (touch.didChord && ctrlActive) {
                                                            ctrlActive = false
                                                        }
                                                    }
                                                    touch.spec.action is KeyAction.ToggleAlt -> {
                                                        if (touch.didChord && altActive) {
                                                            altActive = false
                                                        }
                                                    }
                                                    touch.spec.action is KeyAction.HideKeyboard -> {
                                                        if (change.position.y >= -16f) {
                                                            dispatchNonModifierAction(touch.spec.action)
                                                        }
                                                    }
                                                }
                                                change.consume()
                                            }
                                        }
                                    }

                                    // Safety cleanup for any pointer that vanished without a Release event
                                    val staleIds = activeTouches.keys.filter { it !in presentIds }
                                    if (staleIds.isNotEmpty()) {
                                        staleIds.forEach { id ->
                                            val stale = activeTouches.remove(id)
                                            stale?.longPressJob?.cancel()
                                            stale?.repeatJob?.cancel()
                                            if (stale?.isSpaceSliding == true) {
                                                isSpacebarSlidingUi = false
                                            }
                                            if (stale?.isPunctuationPopupActive == true) {
                                                activePunctuationPopup = null
                                            }
                                            if (stale?.isBackspaceSwiping == true) {
                                                swipeDeleteBadge = null
                                            }
                                        }
                                        syncPhysicallyPressed()
                                        schedulePreviewHide()
                                    }
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = sidePadding,
                                end = sidePadding,
                                top = topPadding,
                                bottom = bottomPadding
                            ),
                        verticalArrangement = Arrangement.spacedBy(verticalGap)
                    ) {
                        rows.forEachIndexed { rowIndex, rowKeys ->
                            val isIndentedLetterRow =
                                mode == KeyboardMode.LETTERS && rowIndex == 1 && !effectiveIsSplit

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(mainRowHeight),
                                horizontalArrangement = Arrangement.spacedBy(horizontalGap),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isIndentedLetterRow) {
                                    Spacer(modifier = Modifier.weight(0.5f))
                                }

                                rowKeys.forEachIndexed { colIndex, keySpec ->
                                    if (keySpec.isSplitGap) {
                                        Spacer(modifier = Modifier.weight(keySpec.weight))
                                    } else {
                                        KeycapSlot(
                                            keyId = KeyId(rowIndex, colIndex),
                                            keySpec = keySpec,
                                            colors = colors,
                                            physicallyPressedKeys = physicallyPressedKeys,
                                            fadingPressedKeys = fadingPressedKeys,
                                            isSpaceSliding = keySpec.isSpacebar && isSpacebarSlidingUi,
                                            modifier = Modifier
                                                .weight(keySpec.weight)
                                                .fillMaxSize()
                                        )
                                    }
                                }

                                if (isIndentedLetterRow) {
                                    Spacer(modifier = Modifier.weight(0.5f))
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        // Floating overlays (Key Preview Popup, Long-Press Punctuation Strip, Swipe-Backspace Badge)
        val gridTopInOuterBoxPx = headroomPx + if (showTopBar) topBarHeightPx else 0f
        if (mode != KeyboardMode.TRACKPAD && mode != KeyboardMode.EMOJI && mode != KeyboardMode.CLIPBOARD && gridSize.width > 0) {
            val punctPopup = activePunctuationPopup
            val delBadge = swipeDeleteBadge
            val preview = activePreview
            when {
                punctPopup != null -> {
                    PunctuationPopupOverlay(
                        state = punctPopup,
                        gridTopOffsetPx = gridTopInOuterBoxPx,
                        containerWidthPx = gridSize.width.toFloat(),
                        colors = colors
                    )
                }
                delBadge != null -> {
                    SwipeDeleteBadgeOverlay(
                        deletedWordCount = delBadge.deletedWordCount,
                        anchorRect = delBadge.anchorRect,
                        gridTopOffsetPx = gridTopInOuterBoxPx,
                        containerWidthPx = gridSize.width.toFloat(),
                        colors = colors
                    )
                }
                preview != null -> {
                    KeyPreviewPopupOverlay(
                        preview = preview,
                        headroomPx = gridTopInOuterBoxPx,
                        containerWidthPx = gridSize.width.toFloat(),
                        colors = colors
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackpadModeView(
    colors: SamsungKeyboardColors,
    totalHeight: Dp,
    uiMovedToTop: Boolean,
    showQuickDock: Boolean,
    audioManager: AudioManager?,
    onSwitchToAbc: () -> Unit,
    onOpenSettings: () -> Unit,
    onHideKeyboard: () -> Unit,
    onToggleMoveUiToTop: () -> Unit,
    onMinimizeKeyboard: () -> Unit,
    onQuickAction: (KeyAction) -> Unit
) {
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val isKeyboardLocked by TrackpadController.isKeyboardLocked.collectAsState()
    val isTrackpadShiftActive by TrackpadController.isTrackpadShiftActive.collectAsState()
    val isServiceConnected by TrackpadController.isServiceConnected.collectAsState()

    val singleTapSlopPx = with(density) { 16.dp.toPx() }
    val twoFingerTapSlopPx = with(density) { 20.dp.toPx() }
    val threeFingerTapSlopPx = with(density) { 26.dp.toPx() }
    val threeFingerSwipeThresholdPx = with(density) { 46.dp.toPx() }
    val moveThresholdPx = with(density) { 3.2.dp.toPx() }
    val holdDragTriggerPx = with(density) { 6.dp.toPx() }

    DisposableEffect(Unit) {
        onDispose {
            TrackpadController.cancelActiveGestures()
        }
    }

    // Full Trackpad Touch Surface with corner black dots
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .clip(TrackpadCornerShape)
            .background(colors.standardKeyBackground)
            .border(1.dp, colors.functionalKeyPressed, TrackpadCornerShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = true)
                    val startTime = System.currentTimeMillis()
                    val initialCursor = TrackpadController.getCursorPosition()
                    val validPointerIds = mutableSetOf(firstDown.id)

                    var maxPointers = 1
                    var secondPointerDownTime = 0L
                    var thirdPointerDownTime = 0L
                    var dragStartCursor = initialCursor
                    var totalMovement = 0f
                    var primaryMoveSinceSecondDown = 0f
                    var secondaryMoveSinceSecondDown = 0f
                    var twoFingerMovement = 0f
                    var threeFingerTotalDx = 0f
                    var threeFingerTotalDy = 0f
                    var threeFingerMovement = 0f
                    var isTwoFingerScrolling = false
                    var isOneFingerHoldDrag = false
                    var didOneFingerHoldDrag = false
                    var didThreeFingerSwipe = false
                    var primaryPointerId = firstDown.id

                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { ch ->
                            if (!ch.previousPressed && ch.pressed && !ch.isConsumed) {
                                validPointerIds.add(ch.id)
                            }
                        }
                        val activeChanges = event.changes.filter { it.pressed && it.id in validPointerIds }
                        if (activeChanges.isEmpty()) {
                            break
                        }

                        val primaryChange = activeChanges.firstOrNull { it.id == primaryPointerId }

                        if (activeChanges.size > maxPointers) {
                            maxPointers = activeChanges.size
                        }
                        if (activeChanges.size >= 2 && secondPointerDownTime == 0L) {
                            secondPointerDownTime = System.currentTimeMillis()
                            primaryMoveSinceSecondDown = 0f
                            secondaryMoveSinceSecondDown = 0f
                            if (secondPointerDownTime - startTime < 150L && totalMovement < twoFingerTapSlopPx) {
                                TrackpadController.setCursorPosition(
                                    initialCursor.first,
                                    initialCursor.second
                                )
                                dragStartCursor = initialCursor
                            } else {
                                dragStartCursor = TrackpadController.getCursorPosition()
                            }
                        }
                        val threeFingerEnabled = KeyssSettings.config.value.trackpadThreeFingerGestures

                        if (activeChanges.size >= 3 && thirdPointerDownTime == 0L) {
                            thirdPointerDownTime = System.currentTimeMillis()
                            threeFingerTotalDx = 0f
                            threeFingerTotalDy = 0f
                            threeFingerMovement = 0f
                            if (threeFingerEnabled && !isOneFingerHoldDrag) {
                                if (isTwoFingerScrolling) {
                                    TrackpadController.endScroll()
                                    isTwoFingerScrolling = false
                                }
                                if (thirdPointerDownTime - startTime < 180L && totalMovement < threeFingerTapSlopPx) {
                                    TrackpadController.setCursorPosition(
                                        initialCursor.first,
                                        initialCursor.second
                                    )
                                }
                            }
                        }

                        if (isOneFingerHoldDrag) {
                            if (primaryChange == null) {
                                // Holding finger lifted: release the held mouse/touch button
                                TrackpadController.endDrag()
                                isOneFingerHoldDrag = false
                            } else {
                                val movingChanges = activeChanges.filter { it.id != primaryPointerId }
                                if (movingChanges.isNotEmpty()) {
                                    var sumDx = 0f
                                    var sumDy = 0f
                                    movingChanges.forEach { ch ->
                                        sumDx += (ch.position.x - ch.previousPosition.x)
                                        sumDy += (ch.position.y - ch.previousPosition.y)
                                    }
                                    val avgDx = sumDx / movingChanges.size
                                    val avgDy = sumDy / movingChanges.size
                                    if (hypot(avgDx, avgDy) > 0f) {
                                        TrackpadController.dragBy(avgDx, avgDy)
                                    }
                                }
                            }
                        } else if (threeFingerEnabled && activeChanges.size >= 3) {
                            if (isTwoFingerScrolling) {
                                TrackpadController.endScroll()
                                isTwoFingerScrolling = false
                            }
                            var sumDx = 0f
                            var sumDy = 0f
                            var movedPointers = 0
                            activeChanges.forEach { ch ->
                                if (ch.previousPressed) {
                                    sumDx += (ch.position.x - ch.previousPosition.x)
                                    sumDy += (ch.position.y - ch.previousPosition.y)
                                    movedPointers++
                                }
                            }
                            if (movedPointers > 0) {
                                val avgDx = sumDx / movedPointers
                                val avgDy = sumDy / movedPointers
                                val stepDist = hypot(avgDx, avgDy)
                                threeFingerTotalDx += avgDx
                                threeFingerTotalDy += avgDy
                                threeFingerMovement += stepDist
                                totalMovement += stepDist

                                if (!didThreeFingerSwipe &&
                                    abs(threeFingerTotalDx) > threeFingerSwipeThresholdPx &&
                                    abs(threeFingerTotalDx) > abs(threeFingerTotalDy) * 1.35f
                                ) {
                                    didThreeFingerSwipe = true
                                    performKeyHaptic(view, context, KeyssSettings.config.value, isLongPress = true)
                                    if (threeFingerTotalDx > 0f) {
                                        TrackpadController.performThreeFingerBack()
                                    } else {
                                        TrackpadController.performThreeFingerForward()
                                    }
                                }
                            }
                        } else if (maxPointers == 1) {
                            val change = primaryChange ?: activeChanges.first()
                            primaryPointerId = change.id
                            val dx = change.position.x - change.previousPosition.x
                            val dy = change.position.y - change.previousPosition.y
                            val stepDist = hypot(dx, dy)
                            totalMovement += stepDist

                            if (totalMovement > moveThresholdPx && stepDist > 0f) {
                                TrackpadController.moveCursorBy(dx, dy)
                            }
                        } else if (activeChanges.size >= 2 && (!threeFingerEnabled || maxPointers == 2)) {
                            val pChange = primaryChange ?: activeChanges.first()
                            val pDx = pChange.position.x - pChange.previousPosition.x
                            val pDy = pChange.position.y - pChange.previousPosition.y
                            val pStep = hypot(pDx, pDy)
                            primaryMoveSinceSecondDown += pStep

                            val otherChanges = activeChanges.filter { it.id != pChange.id }
                            var sDx = 0f
                            var sDy = 0f
                            otherChanges.forEach { ch ->
                                sDx += (ch.position.x - ch.previousPosition.x)
                                sDy += (ch.position.y - ch.previousPosition.y)
                            }
                            val avgSDx = if (otherChanges.isNotEmpty()) sDx / otherChanges.size else 0f
                            val avgSDy = if (otherChanges.isNotEmpty()) sDy / otherChanges.size else 0f
                            val sStep = hypot(avgSDx, avgSDy)
                            secondaryMoveSinceSecondDown += sStep

                            val heldDurationBeforeSecond = secondPointerDownTime - startTime
                            val isHoldThenSecondFinger =
                                heldDurationBeforeSecond >= 90L &&
                                    primaryMoveSinceSecondDown <= singleTapSlopPx * 2.2f
                            val isOneFingerAnchored =
                                primaryMoveSinceSecondDown <= singleTapSlopPx * 1.4f &&
                                    secondaryMoveSinceSecondDown > primaryMoveSinceSecondDown * 1.8f

                            val shouldStartHoldDrag = !isTwoFingerScrolling && (
                                (isHoldThenSecondFinger && secondaryMoveSinceSecondDown > holdDragTriggerPx) ||
                                    (isOneFingerAnchored && secondaryMoveSinceSecondDown > twoFingerTapSlopPx)
                                )

                            if (shouldStartHoldDrag) {
                                isOneFingerHoldDrag = true
                                didOneFingerHoldDrag = true
                                performKeyHaptic(view, context, KeyssSettings.config.value, isLongPress = true)
                                TrackpadController.startDrag(dragStartCursor.first, dragStartCursor.second)
                                if (sStep > 0f) {
                                    TrackpadController.dragBy(avgSDx, avgSDy)
                                }
                            } else {
                                val avgDx = (pDx + sDx) / activeChanges.size
                                val avgDy = (pDy + sDy) / activeChanges.size
                                val stepDist = hypot(avgDx, avgDy)

                                twoFingerMovement += stepDist
                                totalMovement += stepDist

                                if (!isTwoFingerScrolling &&
                                    !isHoldThenSecondFinger &&
                                    !isOneFingerAnchored &&
                                    twoFingerMovement > twoFingerTapSlopPx &&
                                    primaryMoveSinceSecondDown > singleTapSlopPx * 0.8f
                                ) {
                                    isTwoFingerScrolling = true
                                }

                                if (isTwoFingerScrolling && stepDist > 0f) {
                                    TrackpadController.scrollBy(avgDx, avgDy)
                                }
                            }
                        }

                        event.changes.forEach { ch ->
                            if (ch.id in validPointerIds) {
                                ch.consume()
                            }
                        }
                    }

                    if (isOneFingerHoldDrag) {
                        TrackpadController.endDrag()
                    } else if (didThreeFingerSwipe) {
                        if (isTwoFingerScrolling) {
                            TrackpadController.endScroll()
                        }
                    } else if (isTwoFingerScrolling) {
                        TrackpadController.endScroll()
                    } else if (!didOneFingerHoldDrag) {
                        val duration = System.currentTimeMillis() - startTime
                        if (maxPointers == 1 && totalMovement <= singleTapSlopPx && duration < 350L) {
                            TrackpadController.setCursorPosition(
                                initialCursor.first,
                                initialCursor.second
                            )
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                            TrackpadController.performSingleClick()
                        } else if (maxPointers == 2 && totalMovement <= twoFingerTapSlopPx && duration < 450L) {
                            TrackpadController.setCursorPosition(
                                initialCursor.first,
                                initialCursor.second
                            )
                            performKeyHaptic(view, context, KeyssSettings.config.value, isLongPress = true)
                            TrackpadController.performRightClick()
                        } else if (maxPointers >= 3 &&
                            KeyssSettings.config.value.trackpadThreeFingerGestures &&
                            threeFingerMovement <= threeFingerTapSlopPx &&
                            totalMovement <= threeFingerTapSlopPx * 1.35f &&
                            duration < 500L
                        ) {
                            TrackpadController.setCursorPosition(
                                initialCursor.first,
                                initialCursor.second
                            )
                            performKeyHaptic(view, context, KeyssSettings.config.value, isLongPress = true)
                            TrackpadController.performThreeFingerTap()
                        }
                    }
                }
            }
    ) {
        // Top-Left Black Dot: Switch to "ABC" keyboard
        CornerBlackDot(
            modifier = Modifier.align(Alignment.TopStart),
            onClick = {
                performKeyHaptic(view, context, KeyssSettings.config.value)
                onSwitchToAbc()
            }
        )

        // Top-Center Configuration Button (between Top-Left and Top-Right dots)
        TrackpadConfigButton(
            modifier = Modifier.align(Alignment.TopCenter),
            onClick = {
                performKeyHaptic(view, context, KeyssSettings.config.value)
                onOpenSettings()
            }
        )

        // Top-Right Black Dot: Hide keyboard
        CornerBlackDot(
            modifier = Modifier.align(Alignment.TopEnd),
            onClick = {
                performKeyHaptic(view, context, KeyssSettings.config.value)
                onHideKeyboard()
            }
        )

        // Center-Left Shift Button (between Top-Left and Bottom-Left dots)
        TrackpadShiftButton(
            isShiftActive = isTrackpadShiftActive,
            modifier = Modifier.align(Alignment.CenterStart),
            onClick = {
                performKeyHaptic(view, context, KeyssSettings.config.value)
                TrackpadController.toggleTrackpadShift()
            }
        )

        // Center-Right Lock/Unlock Button (between Top-Right and Bottom-Right dots)
        TrackpadLockButton(
            isLocked = isKeyboardLocked,
            modifier = Modifier.align(Alignment.CenterEnd),
            onClick = {
                performKeyHaptic(view, context, KeyssSettings.config.value)
                TrackpadController.toggleKeyboardLocked()
            }
        )

        // Bottom-Left Black Dot: Toggle move UI to top (ON / OFF)
        CornerBlackDot(
            modifier = Modifier.align(Alignment.BottomStart),
            isActive = uiMovedToTop,
            onClick = {
                performKeyHaptic(view, context, KeyssSettings.config.value)
                onToggleMoveUiToTop()
            }
        )

        // Bottom-Right Black Dot: Minimize keyboard into a bottom line
        CornerBlackDot(
            modifier = Modifier.align(Alignment.BottomEnd),
            onClick = {
                performKeyHaptic(view, context, KeyssSettings.config.value)
                onMinimizeKeyboard()
            }
        )

        // Bottom-Center Quick Action Dock (Copy, Paste, Undo, Esc, Enter)
        if (showQuickDock) {
            TrackpadQuickDock(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 42.dp, end = 42.dp, bottom = 5.dp),
                onAction = { action ->
                    val liveCfg = KeyssSettings.config.value
                    performKeyHaptic(view, context, liveCfg)
                    playKeyClickSound(audioManager, action, liveCfg)
                    onQuickAction(action)
                }
            )
        }

        // Helpful 1-tap reconnect banner if Android unbound the Accessibility Service (e.g. after app update)
        if (!isServiceConnected) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(BannerCornerShape)
                    .background(Color(0xCC2A2012))
                    .border(1.dp, Color(0xFFFFC966), BannerCornerShape)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val up = waitForUpOrCancellation()
                            if (up != null) {
                                up.consume()
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                } catch (_: Exception) {
                                }
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Cursor service disconnected · Tap to re-enable",
                    color = Color(0xFFFFD584),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun TrackpadConfigButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(38.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    val up = try {
                        waitForUpOrCancellation()
                    } finally {
                        isPressed = false
                    }
                    if (up != null) {
                        up.consume()
                        currentOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isPressed) Color(0xFF3E67D6) else Color(0xFF0B0B0D))
                .border(
                    width = if (isPressed) 1.5.dp else 1.dp,
                    color = if (isPressed) Color.White else Color(0xFF454752),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val iconColor = if (isPressed) Color.White else Color(0xFFD6D6DF)
                val ringStroke = 1.45.dp.toPx()
                val toothStroke = 1.55.dp.toPx()
                val ringRadius = w * 0.23f
                val toothInner = w * 0.29f
                val toothOuter = w * 0.45f

                for (i in 0 until 8) {
                    val angleRad = Math.toRadians(i * 45.0)
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    drawLine(
                        color = iconColor,
                        start = Offset(cx + cosA * toothInner, cy + sinA * toothInner),
                        end = Offset(cx + cosA * toothOuter, cy + sinA * toothOuter),
                        strokeWidth = toothStroke,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = iconColor,
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = ringStroke)
                )
            }
        }
    }
}

@Composable
private fun TrackpadShiftButton(
    isShiftActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    Box(
        modifier = modifier
            .size(38.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val up = waitForUpOrCancellation()
                    if (up != null) {
                        up.consume()
                        currentOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isShiftActive) Color(0xFF3E67D6) else Color(0xFF0B0B0D))
                .border(
                    width = if (isShiftActive) 1.5.dp else 1.dp,
                    color = if (isShiftActive) Color.White else Color(0xFF454752),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            val shiftPath = remember { Path() }
            Canvas(modifier = Modifier.size(12.dp)) {
                val strokeWidth = 1.6.dp.toPx()
                val w = size.width
                val h = size.height
                val iconColor = if (isShiftActive) Color.White else Color(0xFFD6D6DF)

                shiftPath.reset()
                shiftPath.moveTo(w * 0.50f, h * 0.10f)
                shiftPath.lineTo(w * 0.90f, h * 0.52f)
                shiftPath.lineTo(w * 0.67f, h * 0.52f)
                shiftPath.lineTo(w * 0.67f, h * 0.88f)
                shiftPath.lineTo(w * 0.33f, h * 0.88f)
                shiftPath.lineTo(w * 0.33f, h * 0.52f)
                shiftPath.lineTo(w * 0.10f, h * 0.52f)
                shiftPath.close()
                drawPath(
                    path = shiftPath,
                    color = iconColor,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@Composable
private fun TrackpadLockButton(
    isLocked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    Box(
        modifier = modifier
            .size(38.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val up = waitForUpOrCancellation()
                    if (up != null) {
                        up.consume()
                        currentOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isLocked) Color(0xFF3E67D6) else Color(0xFF0B0B0D))
                .border(
                    width = if (isLocked) 1.5.dp else 1.dp,
                    color = if (isLocked) Color.White else Color(0xFF454752),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val strokeWidth = 1.6.dp.toPx()
                val w = size.width
                val h = size.height
                val iconColor = if (isLocked) Color.White else Color(0xFFD6D6DF)

                // Padlock body (bottom rounded rectangle)
                val bodyWidth = w * 0.78f
                val bodyHeight = h * 0.50f
                val bodyLeft = (w - bodyWidth) / 2f
                val bodyTop = h * 0.46f
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(bodyLeft, bodyTop),
                    size = Size(bodyWidth, bodyHeight),
                    cornerRadius = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx()),
                    style = Stroke(width = strokeWidth)
                )

                // Padlock shackle (top arch)
                val shackleWidth = w * 0.46f
                val shackleLeft = if (isLocked) (w - shackleWidth) / 2f else (w - shackleWidth) / 2f + w * 0.18f
                val shackleTop = if (isLocked) h * 0.08f else h * 0.04f
                drawArc(
                    color = iconColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(shackleLeft, shackleTop),
                    size = Size(shackleWidth, h * 0.48f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Left leg of shackle
                drawLine(
                    color = iconColor,
                    start = Offset(shackleLeft, shackleTop + h * 0.24f),
                    end = Offset(shackleLeft, bodyTop),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                // Right leg of shackle (only connected to body when locked)
                if (isLocked) {
                    drawLine(
                        color = iconColor,
                        start = Offset(shackleLeft + shackleWidth, shackleTop + h * 0.24f),
                        end = Offset(shackleLeft + shackleWidth, bodyTop),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun CornerBlackDot(
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    Box(
        modifier = modifier
            .size(36.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val up = waitForUpOrCancellation()
                    if (up != null) {
                        up.consume()
                        currentOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(if (isActive) Color(0xFF3E67D6) else Color(0xFF0B0B0D))
                .border(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) Color.White else Color(0xFF454752),
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun TrackpadQuickDock(
    modifier: Modifier = Modifier,
    onAction: (KeyAction) -> Unit
) {
    Row(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .height(28.dp)
            .clip(DockPillShape)
            .background(Color(0xDC0B0B0D))
            .border(1.dp, Color(0xFF454752), DockPillShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    waitForUpOrCancellation()?.consume()
                }
            }
            .padding(horizontal = 3.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        TrackpadQuickDockButton(
            label = "Copy",
            modifier = Modifier.weight(1f),
            onClick = { onAction(KeyAction.EditCommand(EditCommandType.COPY)) }
        )
        TrackpadQuickDockButton(
            label = "Paste",
            modifier = Modifier.weight(1f),
            onClick = { onAction(KeyAction.EditCommand(EditCommandType.PASTE)) }
        )
        TrackpadQuickDockButton(
            label = "Undo",
            modifier = Modifier.weight(1f),
            onClick = { onAction(KeyAction.EditCommand(EditCommandType.UNDO)) }
        )
        TrackpadQuickDockButton(
            label = "Esc",
            modifier = Modifier.weight(0.88f),
            onClick = { onAction(KeyAction.SendKeyEvent(KeyEvent.KEYCODE_ESCAPE)) }
        )
        TrackpadQuickDockButton(
            label = "↵",
            isAccent = true,
            modifier = Modifier.weight(0.88f),
            onClick = { onAction(KeyAction.Enter) }
        )
    }
}

@Composable
private fun TrackpadQuickDockButton(
    label: String,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false,
    onClick: () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }
    val bg = when {
        isPressed -> Color(0xFF3E67D6)
        isAccent -> Color(0x443E67D6)
        else -> Color.Transparent
    }
    val textColor = when {
        isPressed -> Color.White
        isAccent -> Color(0xFF9BB8FF)
        else -> Color(0xFFD6D6DF)
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(DockItemShape)
            .background(bg)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    val up = try {
                        waitForUpOrCancellation()
                    } finally {
                        isPressed = false
                    }
                    if (up != null) {
                        up.consume()
                        currentOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = if (isAccent) 13.sp else 11.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun KeyPreviewPopupOverlay(
    preview: KeyPreviewState,
    headroomPx: Float,
    containerWidthPx: Float,
    colors: SamsungKeyboardColors
) {
    val density = LocalDensity.current
    val minWidthPx = with(density) { 48.dp.toPx() }
    val maxWidthPx = with(density) { 64.dp.toPx() }
    val popupWidthPx = (preview.keyRect.width * 1.28f).coerceIn(minWidthPx, maxWidthPx)
    val popupHeightPx = with(density) { 54.dp.toPx() }
    val edgeMarginPx = with(density) { 4.dp.toPx() }
    val gapAboveKeyPx = with(density) { 4.dp.toPx() }

    val popupLeftPx = (preview.keyRect.center.x - popupWidthPx / 2f)
        .coerceIn(edgeMarginPx, (containerWidthPx - popupWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx))
    val popupTopPx = (headroomPx + preview.keyRect.top - popupHeightPx - gapAboveKeyPx)
        .coerceAtLeast(edgeMarginPx)

    val popupWidthDp = with(density) { popupWidthPx.toDp() }
    val popupHeightDp = with(density) { popupHeightPx.toDp() }
    val bgColor = if (preview.isSecondary) colors.accentKeyBackground else colors.popupBackground
    val borderColor = if (preview.isSecondary) Color.White.copy(alpha = 0.45f) else colors.popupBorder
    val textColor = if (preview.isSecondary) Color.White else colors.popupText

    Box(
        modifier = Modifier
            .offset { IntOffset(popupLeftPx.roundToInt(), popupTopPx.roundToInt()) }
            .width(popupWidthDp)
            .height(popupHeightDp)
            .shadow(elevation = 8.dp, shape = PopupCornerShape, clip = false)
            .clip(PopupCornerShape)
            .background(bgColor)
            .border(1.dp, borderColor, PopupCornerShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = preview.text,
            color = textColor,
            fontSize = 28.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun KeycapSlot(
    keyId: KeyId,
    keySpec: KeySpec,
    colors: SamsungKeyboardColors,
    physicallyPressedKeys: Map<KeyId, Boolean>,
    fadingPressedKeys: Map<KeyId, Long>,
    isSpaceSliding: Boolean,
    modifier: Modifier = Modifier
) {
    val isPhysicallyDown = physicallyPressedKeys[keyId] == true
    val isGlowing = isPhysicallyDown || fadingPressedKeys.containsKey(keyId)
    KeycapView(
        keySpec = keySpec,
        colors = colors,
        isPhysicallyDown = isPhysicallyDown,
        isHighlighted = isGlowing,
        isSpaceSliding = isSpaceSliding,
        modifier = modifier
    )
}

@Composable
private fun KeycapView(
    keySpec: KeySpec,
    colors: SamsungKeyboardColors,
    isPhysicallyDown: Boolean,
    isHighlighted: Boolean,
    isSpaceSliding: Boolean,
    modifier: Modifier = Modifier
) {
    val isShiftOneShot = keySpec.icon == KeyIcon.SHIFT_ON
    val faceBgColor = when {
        keySpec.isActiveModifier -> colors.activeModifierBackground
        isSpaceSliding -> colors.accentKeyBackground.copy(alpha = 0.85f)
        keySpec.isAccent -> if (isHighlighted) colors.accentKeyPressed else colors.accentKeyBackground
        isShiftOneShot -> if (isHighlighted) colors.standardKeyPressed else colors.functionalKeyPressed
        keySpec.isFunctional -> if (isHighlighted) colors.functionalKeyPressed else colors.functionalKeyBackground
        else -> if (isHighlighted) colors.standardKeyPressed else colors.standardKeyBackground
    }

    val contentColor = when {
        keySpec.isActiveModifier || keySpec.isAccent || isSpaceSliding -> colors.accentKeyText
        isShiftOneShot -> colors.keyText
        keySpec.isSpacebar -> colors.spaceLabelText
        keySpec.isFunctional -> colors.functionalKeyText
        else -> colors.keyText
    }

    val fontSize = when {
        keySpec.isSpacebar -> 12.5.sp
        keySpec.label.length >= 4 -> 13.sp
        keySpec.label.length == 3 -> 14.sp
        keySpec.label.length == 2 -> 15.sp
        else -> 21.sp
    }

    // Keycap slot with tactile bottom bevel that physically depresses on touch
    Box(
        modifier = modifier
            .padding(top = if (isPhysicallyDown) 1.dp else 0.dp)
            .clip(KeycapCornerShape)
            .background(if (isPhysicallyDown) faceBgColor else colors.keyBevel)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (isPhysicallyDown) 0.dp else 1.5.dp)
                .clip(KeycapCornerShape)
                .background(faceBgColor)
                .then(
                    if (keySpec.isActiveModifier) {
                        Modifier.border(1.5.dp, Color.White, KeycapCornerShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            // Subtle top specular lip for realistic physical keycap feel
            if (!isPhysicallyDown && !keySpec.isActiveModifier) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .align(Alignment.TopCenter)
                        .background(colors.keyTopHighlight)
                )
            }

            // Samsung-style subtle top-right secondary character hint (long-press to type)
            if (keySpec.subLabel != null) {
                Text(
                    text = keySpec.subLabel,
                    color = colors.subLabelText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.5.dp, end = 4.5.dp)
                )
            }

            when {
                isSpaceSliding -> {
                    Text(
                        text = "◀   ▶",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
                keySpec.icon != KeyIcon.NONE -> {
                    KeyVectorIcon(
                        icon = keySpec.icon,
                        color = contentColor,
                        isFilledModifier = keySpec.isActiveModifier
                    )
                }
                else -> {
                    Text(
                        text = keySpec.label,
                        color = contentColor,
                        fontSize = fontSize,
                        fontWeight = when {
                            keySpec.isSpacebar -> FontWeight.Normal
                            keySpec.isFunctional -> FontWeight.Medium
                            else -> FontWeight.Normal
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = if (keySpec.subLabel != null) {
                            Modifier.padding(top = 3.dp)
                        } else {
                            Modifier
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyVectorIcon(
    icon: KeyIcon,
    color: Color,
    isFilledModifier: Boolean = false
) {
    val iconSize = when (icon) {
        KeyIcon.BACKSPACE -> 21.dp
        KeyIcon.ENTER_RETURN, KeyIcon.ENTER_SEARCH, KeyIcon.ENTER_GO,
        KeyIcon.ENTER_SEND, KeyIcon.ENTER_NEXT, KeyIcon.ENTER_DONE -> 20.dp
        KeyIcon.SHIFT_OFF, KeyIcon.SHIFT_ON, KeyIcon.SHIFT_CAPS_LOCK -> 20.dp
        KeyIcon.IME_PICKER -> 20.dp
        KeyIcon.HIDE_KEYBOARD -> 19.dp
        else -> 17.dp
    }

    val path1 = remember { Path() }
    val path2 = remember { Path() }

    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val stroke = 1.85.dp.toPx()
        val strokeStyle = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (icon) {
            KeyIcon.SHIFT_OFF,
            KeyIcon.SHIFT_ON,
            KeyIcon.SHIFT_CAPS_LOCK,
            KeyIcon.SHIFT_MODIFIER -> {
                val isCaps = (icon == KeyIcon.SHIFT_CAPS_LOCK)
                val bottomY = if (isCaps) h * 0.74f else h * 0.86f
                val shoulderY = if (isCaps) h * 0.46f else h * 0.50f
                val topY = if (isCaps) h * 0.08f else h * 0.12f
                path1.reset()
                path1.moveTo(w * 0.50f, topY)
                path1.lineTo(w * 0.88f, shoulderY)
                path1.lineTo(w * 0.66f, shoulderY)
                path1.lineTo(w * 0.66f, bottomY)
                path1.lineTo(w * 0.34f, bottomY)
                path1.lineTo(w * 0.34f, shoulderY)
                path1.lineTo(w * 0.12f, shoulderY)
                path1.close()
                val filled = (icon == KeyIcon.SHIFT_ON || icon == KeyIcon.SHIFT_CAPS_LOCK || isFilledModifier)
                drawPath(
                    path = path1,
                    color = color,
                    style = if (filled) Fill else strokeStyle
                )
                if (isCaps) {
                    drawLine(
                        color = color,
                        start = Offset(w * 0.24f, h * 0.91f),
                        end = Offset(w * 0.76f, h * 0.91f),
                        strokeWidth = stroke * 1.15f,
                        cap = StrokeCap.Round
                    )
                }
            }

            KeyIcon.BACKSPACE -> {
                path1.reset()
                path1.moveTo(w * 0.32f, h * 0.20f)
                path1.lineTo(w * 0.90f, h * 0.20f)
                path1.lineTo(w * 0.90f, h * 0.80f)
                path1.lineTo(w * 0.32f, h * 0.80f)
                path1.lineTo(w * 0.10f, h * 0.50f)
                path1.close()
                drawPath(path = path1, color = color, style = strokeStyle)
                val xCx = w * 0.59f
                val xCy = h * 0.50f
                val r = w * 0.13f
                drawLine(
                    color = color,
                    start = Offset(xCx - r, xCy - r),
                    end = Offset(xCx + r, xCy + r),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(xCx + r, xCy - r),
                    end = Offset(xCx - r, xCy + r),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }

            KeyIcon.ENTER_RETURN -> {
                path1.reset()
                path1.moveTo(w * 0.80f, h * 0.22f)
                path1.lineTo(w * 0.80f, h * 0.58f)
                path1.lineTo(w * 0.22f, h * 0.58f)
                drawPath(path = path1, color = color, style = strokeStyle)
                path2.reset()
                path2.moveTo(w * 0.40f, h * 0.40f)
                path2.lineTo(w * 0.20f, h * 0.58f)
                path2.lineTo(w * 0.40f, h * 0.76f)
                drawPath(path = path2, color = color, style = strokeStyle)
            }

            KeyIcon.ENTER_SEARCH -> {
                val radius = w * 0.28f
                val center = Offset(w * 0.44f, h * 0.44f)
                drawCircle(
                    color = color,
                    radius = radius,
                    center = center,
                    style = strokeStyle
                )
                drawLine(
                    color = color,
                    start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
                    end = Offset(w * 0.84f, h * 0.84f),
                    strokeWidth = stroke * 1.1f,
                    cap = StrokeCap.Round
                )
            }

            KeyIcon.ENTER_GO, KeyIcon.ENTER_NEXT -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.18f, h * 0.50f),
                    end = Offset(w * 0.80f, h * 0.50f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                path1.reset()
                path1.moveTo(w * 0.54f, h * 0.24f)
                path1.lineTo(w * 0.82f, h * 0.50f)
                path1.lineTo(w * 0.54f, h * 0.76f)
                drawPath(path = path1, color = color, style = strokeStyle)
            }

            KeyIcon.ENTER_SEND -> {
                path1.reset()
                path1.moveTo(w * 0.14f, h * 0.18f)
                path1.lineTo(w * 0.88f, h * 0.50f)
                path1.lineTo(w * 0.14f, h * 0.82f)
                path1.lineTo(w * 0.28f, h * 0.54f)
                path1.lineTo(w * 0.56f, h * 0.50f)
                path1.lineTo(w * 0.28f, h * 0.46f)
                path1.close()
                drawPath(path = path1, color = color, style = Fill)
            }

            KeyIcon.ENTER_DONE -> {
                path1.reset()
                path1.moveTo(w * 0.18f, h * 0.52f)
                path1.lineTo(w * 0.41f, h * 0.75f)
                path1.lineTo(w * 0.84f, h * 0.27f)
                drawPath(path = path1, color = color, style = strokeStyle)
            }

            KeyIcon.HIDE_KEYBOARD -> {
                path1.reset()
                path1.moveTo(w * 0.22f, h * 0.36f)
                path1.lineTo(w * 0.50f, h * 0.66f)
                path1.lineTo(w * 0.78f, h * 0.36f)
                drawPath(path = path1, color = color, style = strokeStyle)
            }

            KeyIcon.MOVE_UI_TOP -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.20f, h * 0.18f),
                    end = Offset(w * 0.80f, h * 0.18f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.50f, h * 0.86f),
                    end = Offset(w * 0.50f, h * 0.32f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                path1.reset()
                path1.moveTo(w * 0.28f, h * 0.52f)
                path1.lineTo(w * 0.50f, h * 0.30f)
                path1.lineTo(w * 0.72f, h * 0.52f)
                drawPath(path = path1, color = color, style = strokeStyle)
            }

            KeyIcon.IME_PICKER -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.08f, h * 0.20f),
                    size = Size(w * 0.84f, h * 0.60f),
                    cornerRadius = CornerRadius(2.2.dp.toPx(), 2.2.dp.toPx()),
                    style = Stroke(width = stroke * 0.85f)
                )
                val dotR = 1.05.dp.toPx()
                val row1Y = h * 0.38f
                val row2Y = h * 0.54f
                for (i in 0..3) {
                    val cx = w * (0.24f + i * 0.173f)
                    drawCircle(color = color, radius = dotR, center = Offset(cx, row1Y))
                    drawCircle(color = color, radius = dotR, center = Offset(cx, row2Y))
                }
                drawLine(
                    color = color,
                    start = Offset(w * 0.30f, h * 0.68f),
                    end = Offset(w * 0.70f, h * 0.68f),
                    strokeWidth = stroke * 0.85f,
                    cap = StrokeCap.Round
                )
            }

            KeyIcon.ARROW_UP -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.50f, h * 0.82f),
                    end = Offset(w * 0.50f, h * 0.20f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                path1.reset()
                path1.moveTo(w * 0.24f, h * 0.44f)
                path1.lineTo(w * 0.50f, h * 0.18f)
                path1.lineTo(w * 0.76f, h * 0.44f)
                drawPath(path = path1, color = color, style = strokeStyle)
            }

            KeyIcon.ARROW_DOWN -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.50f, h * 0.18f),
                    end = Offset(w * 0.50f, h * 0.80f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                path1.reset()
                path1.moveTo(w * 0.24f, h * 0.56f)
                path1.lineTo(w * 0.50f, h * 0.82f)
                path1.lineTo(w * 0.76f, h * 0.56f)
                drawPath(path = path1, color = color, style = strokeStyle)
            }

            KeyIcon.ARROW_LEFT -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.82f, h * 0.50f),
                    end = Offset(w * 0.20f, h * 0.50f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                path1.reset()
                path1.moveTo(w * 0.44f, h * 0.24f)
                path1.lineTo(w * 0.18f, h * 0.50f)
                path1.lineTo(w * 0.44f, h * 0.76f)
                drawPath(path = path1, color = color, style = strokeStyle)
            }

            KeyIcon.ARROW_RIGHT -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.18f, h * 0.50f),
                    end = Offset(w * 0.80f, h * 0.50f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                path1.reset()
                path1.moveTo(w * 0.56f, h * 0.24f)
                path1.lineTo(w * 0.82f, h * 0.50f)
                path1.lineTo(w * 0.56f, h * 0.76f)
                drawPath(path = path1, color = color, style = strokeStyle)
            }

            KeyIcon.NONE -> Unit
        }
    }
}
