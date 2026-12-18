package com.ark.keyss

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        KeyssSettings.init(this)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF3E67D6),
                    background = Color(0xFF121318),
                    surface = Color(0xFF1C1E25)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    KeyssConfigurationScreen(
                        onBack = { finish() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        TrackpadController.setSettingsOpen(true)
    }

    override fun onPause() {
        TrackpadController.setSettingsOpen(false)
        super.onPause()
    }
}

@Composable
fun KeyssConfigurationScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val config by KeyssSettings.config.collectAsState()
    val isAccessibilityConnected by TrackpadController.isServiceConnected.collectAsState()
    val learnedWordCount by EnglishWordSuggester.learnedWordCount.collectAsState()
    remember(context) { EnglishWordSuggester.init(context); true }
    var testText by remember { mutableStateOf("") }
    var lastKeyLog by remember { mutableStateOf("Tap the box above to test vibration, sound, popups, and height") }
    var isSandboxFocused by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(imeBottomPx, isSandboxFocused, scrollState.maxValue) {
        if (isSandboxFocused && imeBottomPx > 0) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121318))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E2028))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                val backArrowPath = remember { Path() }
                Canvas(modifier = Modifier.size(18.dp)) {
                    val w = size.width
                    val h = size.height
                    val stroke = 2.dp.toPx()
                    val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.80f, h * 0.50f),
                        end = Offset(w * 0.22f, h * 0.50f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    backArrowPath.reset()
                    backArrowPath.moveTo(w * 0.46f, h * 0.24f)
                    backArrowPath.lineTo(w * 0.20f, h * 0.50f)
                    backArrowPath.lineTo(w * 0.46f, h * 0.76f)
                    drawPath(path = backArrowPath, color = Color.White, style = style)
                }
            }

            Spacer(modifier = Modifier.size(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Keyss Configuration",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Changes apply immediately",
                    fontSize = 12.sp,
                    color = Color(0xFF9397A8)
                )
            }

            TextButton(
                onClick = {
                    KeyssSettings.resetToDefaults(context)
                    performKeyHaptic(view, context, KeyssSettings.config.value)
                }
            ) {
                Text(
                    text = "Reset",
                    color = Color(0xFF7CA2FF),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // SECTION 1: TOUCH FEEDBACK
            SettingsSectionCard(title = "Touch Feedback") {
                SettingToggleRow(
                    title = "Touch Vibrate",
                    subtitle = "Haptic feedback when pressing keys and trackpad",
                    checked = config.touchVibrate,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(touchVibrate = enabled) }
                        if (enabled) {
                            performKeyHaptic(view, context, KeyssSettings.config.value)
                        }
                    }
                )

                SectionDivider()

                SettingSegmentedRow(
                    title = "Vibration Strength",
                    subtitle = "Choose tactile intensity for keypresses",
                    options = VibrationStrength.entries.map { it.label },
                    selectedIndex = VibrationStrength.entries.indexOf(config.vibrationStrength),
                    enabled = config.touchVibrate,
                    onSelect = { idx ->
                        val strength = VibrationStrength.entries[idx]
                        KeyssSettings.update(context) { it.copy(vibrationStrength = strength) }
                        performKeyHaptic(view, context, KeyssSettings.config.value)
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Touch Sound",
                    subtitle = "Keyboard click sound (muted automatically in Silent/Vibrate mode)",
                    checked = config.touchSound,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(touchSound = enabled) }
                        if (enabled) {
                            playKeyClickSound(audioManager, KeyAction.CommitText("a"), KeyssSettings.config.value)
                        }
                    }
                )

                SectionDivider()

                SettingSliderRow(
                    title = "Sound Volume",
                    valueLabel = "${(config.soundVolume * 100f).roundToInt()}%",
                    value = config.soundVolume,
                    valueRange = 0.1f..1.0f,
                    enabled = config.touchSound,
                    onValueChange = { vol ->
                        KeyssSettings.update(context) { it.copy(soundVolume = vol) }
                    },
                    onValueChangeFinished = {
                        playKeyClickSound(audioManager, KeyAction.CommitText("a"), KeyssSettings.config.value)
                    }
                )
            }

            // SECTION 2: TYPING & LAYOUT
            SettingsSectionCard(title = "Typing & Layout") {
                SettingToggleRow(
                    title = "Word Suggestions (English)",
                    subtitle = "Show English word completions & smart punctuation above the keyboard",
                    checked = config.wordSuggestions,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(wordSuggestions = enabled) }
                        if (!enabled) {
                            TrackpadController.updateSuggestions(emptyList())
                        } else {
                            TrackpadController.imeService?.refreshSuggestions()
                        }
                        TrackpadController.imeService?.refreshInsets()
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Top Utility & Clipboard Bar",
                    subtitle = "Show 1-tap Paste, Clipboard history, Emoji, Copy, Undo & armed CTRL/OPT badges when idle",
                    checked = config.showUtilityBar,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(showUtilityBar = enabled) }
                        TrackpadController.imeService?.refreshInsets()
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Learn Typed Words",
                    subtitle = "Remember frequently typed words & identifiers in suggestions ($learnedWordCount learned)",
                    checked = config.learnTypedWords,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(learnTypedWords = enabled) }
                        TrackpadController.imeService?.refreshSuggestions()
                    }
                )

                if (learnedWordCount > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF282B36))
                                .clickable {
                                    EnglishWordSuggester.clearLearnedWords(context)
                                    performKeyHaptic(view, context, KeyssSettings.config.value)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Clear Learned Words ($learnedWordCount)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFFF8E8E)
                            )
                        }
                    }
                }

                SectionDivider()

                SettingToggleRow(
                    title = "Split Keyboard (Unfolded)",
                    subtitle = "Split keys into left & right halves on wide/unfolded screens for thumb comfort",
                    checked = config.splitKeyboard,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(splitKeyboard = enabled) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Swipe Backspace to Delete Words",
                    subtitle = "Swipe left from Backspace to delete whole words (swipe right before lifting to restore)",
                    checked = config.swipeBackspaceWordDelete,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(swipeBackspaceWordDelete = enabled) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Double-Space for Period",
                    subtitle = "Tap Space twice quickly in prose fields to insert \". \" (disabled in code/SQL)",
                    checked = config.doubleSpacePeriod,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(doubleSpacePeriod = enabled) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Key Preview Popup",
                    subtitle = "Show floating magnified character bubble above pressed keys",
                    checked = config.keyPreviewPopup,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(keyPreviewPopup = enabled) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Secondary Symbols",
                    subtitle = "Show corner hints (1–0, symbols, ☺) and type them on long-press (hold \".\" for punctuation strip)",
                    checked = config.showSecondarySymbols,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(showSecondarySymbols = enabled) }
                    }
                )

                SectionDivider()

                SettingSliderRow(
                    title = "Long-Press Delay",
                    valueLabel = "${config.longPressDelayMs} ms",
                    value = config.longPressDelayMs.toFloat(),
                    valueRange = 200f..500f,
                    enabled = true,
                    onValueChange = { ms ->
                        val snapped = ((ms / 10f).roundToInt() * 10).coerceIn(200, 500)
                        KeyssSettings.update(context) { it.copy(longPressDelayMs = snapped) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Auto-Capitalization",
                    subtitle = "Capitalize first letter of sentences in chat/notes (off in code/SQL)",
                    checked = config.autoCapitalization,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(autoCapitalization = enabled) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Spacebar Cursor Slide",
                    subtitle = "Swipe left or right across Spacebar to move the text cursor",
                    checked = config.spacebarCursorSlide,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(spacebarCursorSlide = enabled) }
                    }
                )

                SectionDivider()

                SettingSegmentedRow(
                    title = "Keyboard Theme",
                    subtitle = "Switch between System, Dark, pure AMOLED Black, or Light",
                    options = KeyboardThemeMode.entries.map { it.label },
                    selectedIndex = KeyboardThemeMode.entries.indexOf(config.keyboardTheme),
                    enabled = true,
                    onSelect = { idx ->
                        val theme = KeyboardThemeMode.entries[idx]
                        KeyssSettings.update(context) { it.copy(keyboardTheme = theme) }
                    }
                )

                SectionDivider()

                SettingSegmentedRow(
                    title = "Keyboard Height",
                    subtitle = "Adjust key row height across keyboard and trackpad",
                    options = KeyboardHeightPreset.entries.map { it.label },
                    selectedIndex = KeyboardHeightPreset.entries.indexOf(config.keyboardHeight),
                    enabled = true,
                    onSelect = { idx ->
                        val preset = KeyboardHeightPreset.entries[idx]
                        KeyssSettings.update(context) { it.copy(keyboardHeight = preset) }
                    }
                )
            }

            // SECTION 3: TRACKPAD
            SettingsSectionCard(title = "Trackpad") {
                SettingSegmentedRow(
                    title = "Cursor Size",
                    subtitle = "Adjust floating trackpad pointer size",
                    options = CursorSizePreset.entries.map { it.label },
                    selectedIndex = CursorSizePreset.entries.indexOf(config.cursorSize),
                    enabled = true,
                    onSelect = { idx ->
                        val sizePreset = CursorSizePreset.entries[idx]
                        KeyssSettings.update(context) { it.copy(cursorSize = sizePreset) }
                        TrackpadController.refreshCursorAppearance()
                    }
                )

                SectionDivider()

                SettingSliderRow(
                    title = "Cursor Speed",
                    valueLabel = String.format(Locale.US, "%.1fx", config.trackpadCursorSpeed),
                    value = config.trackpadCursorSpeed,
                    valueRange = 0.5f..2.0f,
                    enabled = true,
                    onValueChange = { spd ->
                        val snapped = (spd * 10f).roundToInt() / 10f
                        KeyssSettings.update(context) { it.copy(trackpadCursorSpeed = snapped) }
                    }
                )

                SectionDivider()

                SettingSliderRow(
                    title = "Two-Finger Scroll Speed",
                    valueLabel = String.format(Locale.US, "%.1fx", config.trackpadScrollSpeed),
                    value = config.trackpadScrollSpeed,
                    valueRange = 0.5f..2.0f,
                    enabled = true,
                    onValueChange = { spd ->
                        val snapped = (spd * 10f).roundToInt() / 10f
                        KeyssSettings.update(context) { it.copy(trackpadScrollSpeed = snapped) }
                    }
                )

                SectionDivider()

                SettingSliderRow(
                    title = "Spacebar Hold for Trackpad",
                    valueLabel = "${config.trackpadHoldDelayMs} ms",
                    value = config.trackpadHoldDelayMs.toFloat(),
                    valueRange = 250f..600f,
                    enabled = true,
                    onValueChange = { ms ->
                        val snapped = ((ms / 10f).roundToInt() * 10).coerceIn(250, 600)
                        KeyssSettings.update(context) { it.copy(trackpadHoldDelayMs = snapped) }
                    }
                )

                SectionDivider()

                SettingSegmentedRow(
                    title = "Scroll Direction",
                    subtitle = "Natural matches touchscreen/macOS; Classic reverses two-finger scroll",
                    options = listOf("Natural", "Classic"),
                    selectedIndex = if (config.trackpadNaturalScroll) 0 else 1,
                    enabled = true,
                    onSelect = { idx ->
                        KeyssSettings.update(context) { it.copy(trackpadNaturalScroll = (idx == 0)) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Precision Fine-Aim",
                    subtitle = "Smooth damping on ultra-slow finger movements for 1-character targeting",
                    checked = config.trackpadPrecisionAim,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(trackpadPrecisionAim = enabled) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Three-Finger Gestures",
                    subtitle = "3-finger tap clicks & pastes at cursor; 3-finger swipe right/left goes Back/Forward",
                    checked = config.trackpadThreeFingerGestures,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(trackpadThreeFingerGestures = enabled) }
                    }
                )

                SectionDivider()

                SettingToggleRow(
                    title = "Trackpad Quick Action Dock",
                    subtitle = "Pin Copy, Paste, Undo, Esc, and Enter along the bottom edge of the Touch Panel",
                    checked = config.trackpadQuickDock,
                    onCheckedChange = { enabled ->
                        KeyssSettings.update(context) { it.copy(trackpadQuickDock = enabled) }
                    }
                )
            }

            // SECTION 3B: TOUCH PANEL DOCUMENTATION & VISUAL GUIDE
            SettingsSectionCard(title = "Touch Panel Guide") {
                TouchPanelDiagram()

                SectionDivider()

                Text(
                    text = "Corner & Edge Buttons",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD6DAEA),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GuideButtonItem(
                        badgeType = GuideBadgeType.DOT,
                        position = "Top-Left Dot",
                        description = "Switch back to ABC letter keyboard"
                    )
                    GuideButtonItem(
                        badgeType = GuideBadgeType.CONFIG,
                        position = "Top-Center (Gear)",
                        description = "Open this Keyss Configuration page"
                    )
                    GuideButtonItem(
                        badgeType = GuideBadgeType.DOT,
                        position = "Top-Right Dot",
                        description = "Hide keyboard completely"
                    )
                    GuideButtonItem(
                        badgeType = GuideBadgeType.SHIFT,
                        position = "Mid-Left (Shift)",
                        description = "Toggle Shift + Click text selection from last cursor (shows a blue ⇧ badge on the cursor until toggled OFF)"
                    )
                    GuideButtonItem(
                        badgeType = GuideBadgeType.LOCK,
                        position = "Mid-Right (Lock)",
                        description = "Lock / Unlock keyboard open so apps cannot dismiss the trackpad"
                    )
                    GuideButtonItem(
                        badgeType = GuideBadgeType.DOT_ACTIVE,
                        position = "Bottom-Left Dot",
                        description = "Toggle Move UI to Top ON/OFF (lights up blue when active)"
                    )
                    GuideButtonItem(
                        badgeType = GuideBadgeType.DOCK,
                        position = "Bottom-Center (Quick Dock)",
                        description = "1-tap Copy, Paste, Undo, Esc, and Enter right from the Touch Panel"
                    )
                    GuideButtonItem(
                        badgeType = GuideBadgeType.DOT,
                        position = "Bottom-Right Dot",
                        description = "Minimize keyboard into a thin bottom bar (tap the bar to restore)"
                    )
                }

                SectionDivider()

                Text(
                    text = "Touch Panel Gestures",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD6DAEA),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    GuideGestureItem(
                        gesture = "Long-Press Spacebar",
                        action = "Enter Touch Panel mode from any keyboard page"
                    )
                    GuideGestureItem(
                        gesture = "1-Finger Move",
                        action = "Move the on-screen cursor pointer (slow moves engage Precision Fine-Aim)"
                    )
                    GuideGestureItem(
                        gesture = "1-Finger Tap",
                        action = "Left click (or Shift + Click selection when Shift is ON)"
                    )
                    GuideGestureItem(
                        gesture = "Double / Triple Tap",
                        action = "Double-click to select a word, or triple-click to select a line"
                    )
                    GuideGestureItem(
                        gesture = "2-Finger Tap",
                        action = "Right click (opens context menu)"
                    )
                    GuideGestureItem(
                        gesture = "2-Finger Drag",
                        action = "Scroll vertically or horizontally (Natural or Classic direction)"
                    )
                    GuideGestureItem(
                        gesture = "3-Finger Tap",
                        action = "Middle-click paste (clicks at cursor and pastes clipboard)"
                    )
                    GuideGestureItem(
                        gesture = "3-Finger Swipe → / ←",
                        action = "Navigate Back (swipe right) or Forward (swipe left)"
                    )
                    GuideGestureItem(
                        gesture = "1-Finger Hold + 2nd Move",
                        action = "Drag to select text with live blue preview box"
                    )
                }
            }

            // SECTION 4: SYSTEM SETUP
            SettingsSectionCard(title = "System & Services") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Trackpad Accessibility Service",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Text(
                            text = if (isAccessibilityConnected) {
                                "Connected and ready for cursor, clicks & scrolling"
                            } else {
                                "Not connected — open Accessibility Settings and toggle Keyss OFF then ON"
                            },
                            fontSize = 12.sp,
                            color = Color(0xFF9397A8)
                        )
                    }
                    Spacer(modifier = Modifier.size(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isAccessibilityConnected) Color(0xFF1F4E35) else Color(0xFF4D3816)
                            )
                            .clickable {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                } catch (_: Exception) {
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isAccessibilityConnected) "Connected" else "Enable",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isAccessibilityConnected) Color(0xFF6CE5A2) else Color(0xFFFFC966)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B2E38))
                    ) {
                        Text("IME Settings", color = Color.White, fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.showInputMethodPicker()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E67D6))
                    ) {
                        Text("Switch Keyboard", color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            // SECTION 5: LIVE TEST SANDBOX
            SettingsSectionCard(title = "Live Test Sandbox") {
                OutlinedTextField(
                    value = testText,
                    onValueChange = { testText = it },
                    label = { Text("Tap here to test Keyss settings live") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .onFocusChanged { isSandboxFocused = it.isFocused }
                        .onKeyEvent { event ->
                            if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                val codeName = KeyEvent.keyCodeToString(event.nativeKeyEvent.keyCode)
                                val mods = buildList {
                                    if (event.nativeKeyEvent.isCtrlPressed) add("CTRL")
                                    if (event.nativeKeyEvent.isAltPressed) add("OPT/ALT")
                                    if (event.nativeKeyEvent.isShiftPressed) add("SHIFT")
                                }
                                val modPrefix = if (mods.isNotEmpty()) "${mods.joinToString("+")} + " else ""
                                lastKeyLog = "KeyEvent: $modPrefix$codeName"
                            }
                            false
                        },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF3E67D6),
                        unfocusedBorderColor = Color(0xFF3A3C47)
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = lastKeyLog,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF7CA2FF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF14151B), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title.uppercase(),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = Color(0xFF7CA2FF),
            modifier = Modifier.padding(start = 6.dp)
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E25)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        thickness = 0.8.dp,
        color = Color(0xFF2A2D37)
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF9397A8),
                lineHeight = 16.sp
            )
        }
        Spacer(modifier = Modifier.size(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF3E67D6),
                uncheckedThumbColor = Color(0xFFB5B8C6),
                uncheckedTrackColor = Color(0xFF2D303B),
                uncheckedBorderColor = Color(0xFF424554)
            )
        )
    }
}

@Composable
private fun SettingSegmentedRow(
    title: String,
    subtitle: String,
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.42f),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF9397A8)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF13151B))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val isSelected = (idx == selectedIndex)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) Color(0xFF3E67D6) else Color.Transparent)
                        .then(
                            if (isSelected) {
                                Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable(enabled = enabled) { onSelect(idx) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) Color.White else Color(0xFFB3B7C7),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.42f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = valueLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF7CA2FF)
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color(0xFF3E67D6),
                inactiveTrackColor = Color(0xFF2D303B)
            )
        )
    }
}

private enum class GuideBadgeType {
    DOT,
    DOT_ACTIVE,
    CONFIG,
    SHIFT,
    LOCK,
    DOCK
}

@Composable
private fun TouchPanelDiagram() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF2E3038))
            .border(1.dp, Color(0xFF454854), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        // Subtle center label
        Text(
            text = "Touch Surface",
            fontSize = 11.5.sp,
            color = Color(0xFF83889B),
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Center)
        )

        // Top-Left: ABC
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            GuideBadge(GuideBadgeType.DOT, compact = true)
            DiagramChip("ABC")
        }

        // Top-Center: Config
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            GuideBadge(GuideBadgeType.CONFIG, compact = true)
            DiagramChip("Config")
        }

        // Top-Right: Hide
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DiagramChip("Hide")
            GuideBadge(GuideBadgeType.DOT, compact = true)
        }

        // Mid-Left: Shift
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            GuideBadge(GuideBadgeType.SHIFT, compact = true)
            DiagramChip("Shift")
        }

        // Mid-Right: Lock
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DiagramChip("Lock")
            GuideBadge(GuideBadgeType.LOCK, compact = true)
        }

        // Bottom-Left: Move UI
        Row(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            GuideBadge(GuideBadgeType.DOT_ACTIVE, compact = true)
            DiagramChip("Move UI")
        }

        // Bottom-Center: Quick Dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xDC0B0B0D))
                .border(1.dp, Color(0xFF454752), RoundedCornerShape(8.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Quick Dock",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFD6DAEA),
                maxLines = 1
            )
        }

        // Bottom-Right: Minimize
        Row(
            modifier = Modifier.align(Alignment.BottomEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DiagramChip("Minimize")
            GuideBadge(GuideBadgeType.DOT, compact = true)
        }
    }
}

@Composable
private fun DiagramChip(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFFD6DAEA),
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF1A1C23).copy(alpha = 0.85f))
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
    )
}

@Composable
private fun GuideBadge(type: GuideBadgeType, compact: Boolean = false) {
    val circleSize = when {
        type == GuideBadgeType.DOT || type == GuideBadgeType.DOT_ACTIVE -> if (compact) 12.dp else 14.dp
        else -> if (compact) 18.dp else 22.dp
    }
    val iconSize = if (compact) 10.dp else 12.dp
    val isActiveDot = (type == GuideBadgeType.DOT_ACTIVE)

    Box(
        modifier = Modifier
            .size(if (compact) circleSize else 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(circleSize)
                .clip(CircleShape)
                .background(if (isActiveDot) Color(0xFF3E67D6) else Color(0xFF0B0B0D))
                .border(
                    width = if (isActiveDot) 1.4.dp else 1.dp,
                    color = if (isActiveDot) Color.White else Color(0xFF555866),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            when (type) {
                GuideBadgeType.CONFIG -> {
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val w = size.width
                        val cx = w / 2f
                        val cy = size.height / 2f
                        val iconColor = Color(0xFFD6D6DF)
                        val ringStroke = 1.25.dp.toPx()
                        val toothStroke = 1.35.dp.toPx()
                        val ringRadius = w * 0.23f
                        val toothInner = w * 0.29f
                        val toothOuter = w * 0.45f
                        for (i in 0 until 8) {
                            val rad = Math.toRadians(i * 45.0)
                            val c = cos(rad).toFloat()
                            val s = sin(rad).toFloat()
                            drawLine(
                                color = iconColor,
                                start = Offset(cx + c * toothInner, cy + s * toothInner),
                                end = Offset(cx + c * toothOuter, cy + s * toothOuter),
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
                GuideBadgeType.SHIFT -> {
                    val shiftGuidePath = remember { Path() }
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val w = size.width
                        val h = size.height
                        shiftGuidePath.reset()
                        shiftGuidePath.moveTo(w * 0.50f, h * 0.12f)
                        shiftGuidePath.lineTo(w * 0.88f, h * 0.52f)
                        shiftGuidePath.lineTo(w * 0.66f, h * 0.52f)
                        shiftGuidePath.lineTo(w * 0.66f, h * 0.86f)
                        shiftGuidePath.lineTo(w * 0.34f, h * 0.86f)
                        shiftGuidePath.lineTo(w * 0.34f, h * 0.52f)
                        shiftGuidePath.lineTo(w * 0.12f, h * 0.52f)
                        shiftGuidePath.close()
                        drawPath(
                            path = shiftGuidePath,
                            color = Color(0xFFD6D6DF),
                            style = Stroke(
                                width = 1.35.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
                GuideBadgeType.LOCK -> {
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val w = size.width
                        val h = size.height
                        val stroke = 1.35.dp.toPx()
                        val iconColor = Color(0xFFD6D6DF)
                        val bodyW = w * 0.76f
                        val bodyH = h * 0.48f
                        val bodyL = (w - bodyW) / 2f
                        val bodyT = h * 0.46f
                        drawRoundRect(
                            color = iconColor,
                            topLeft = Offset(bodyL, bodyT),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                            style = Stroke(width = stroke)
                        )
                        val shackleW = w * 0.44f
                        val shackleL = (w - shackleW) / 2f
                        val shackleT = h * 0.08f
                        drawArc(
                            color = iconColor,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(shackleL, shackleT),
                            size = Size(shackleW, h * 0.46f),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawLine(
                            color = iconColor,
                            start = Offset(shackleL, shackleT + h * 0.23f),
                            end = Offset(shackleL, bodyT),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = iconColor,
                            start = Offset(shackleL + shackleW, shackleT + h * 0.23f),
                            end = Offset(shackleL + shackleW, bodyT),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
                GuideBadgeType.DOCK -> {
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val w = size.width
                        val h = size.height
                        val barColor = Color(0xFFD6D6DF)
                        val stroke = 1.4.dp.toPx()
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(w * 0.06f, h * 0.24f),
                            size = Size(w * 0.88f, h * 0.52f),
                            cornerRadius = CornerRadius(h * 0.26f, h * 0.26f),
                            style = Stroke(width = stroke)
                        )
                        val dotR = 1.05.dp.toPx()
                        drawCircle(color = barColor, radius = dotR, center = Offset(w * 0.28f, h * 0.50f))
                        drawCircle(color = barColor, radius = dotR, center = Offset(w * 0.50f, h * 0.50f))
                        drawCircle(color = barColor, radius = dotR, center = Offset(w * 0.72f, h * 0.50f))
                    }
                }
                GuideBadgeType.DOT, GuideBadgeType.DOT_ACTIVE -> Unit
            }
        }
    }
}

@Composable
private fun GuideButtonItem(
    badgeType: GuideBadgeType,
    position: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        GuideBadge(type = badgeType, compact = false)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = position,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = Color(0xFF9397A8),
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun GuideGestureItem(
    gesture: String,
    action: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = gesture,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF7CA2FF),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF141722))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = action,
            fontSize = 12.5.sp,
            color = Color(0xFFC5C9D8),
            lineHeight = 17.sp,
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp)
        )
    }
}
