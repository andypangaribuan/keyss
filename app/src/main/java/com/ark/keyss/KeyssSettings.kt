package com.ark.keyss

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class VibrationStrength(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    MEDIUM("medium", "Medium"),
    STRONG("strong", "Strong");

    companion object {
        fun fromKey(key: String?): VibrationStrength =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class KeyboardHeightPreset(val key: String, val label: String) {
    COMPACT("compact", "Compact"),
    NORMAL("normal", "Normal"),
    TALL("tall", "Tall");

    companion object {
        fun fromKey(key: String?): KeyboardHeightPreset =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class KeyboardThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    DARK("dark", "Dark"),
    AMOLED("amoled", "AMOLED"),
    LIGHT("light", "Light");

    companion object {
        fun fromKey(key: String?): KeyboardThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class CursorSizePreset(val key: String, val label: String, val scale: Float) {
    SMALL("small", "Small", 0.8f),
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Large", 1.32f);

    companion object {
        fun fromKey(key: String?): CursorSizePreset =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

data class KeyssConfig(
    val touchVibrate: Boolean = true,
    val vibrationStrength: VibrationStrength = VibrationStrength.SYSTEM,
    val touchSound: Boolean = true,
    val soundVolume: Float = 0.5f,
    val wordSuggestions: Boolean = true,
    val showUtilityBar: Boolean = true,
    val learnTypedWords: Boolean = true,
    val splitKeyboard: Boolean = false,
    val swipeBackspaceWordDelete: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val keyPreviewPopup: Boolean = true,
    val showSecondarySymbols: Boolean = true,
    val longPressDelayMs: Int = 300,
    val autoCapitalization: Boolean = true,
    val spacebarCursorSlide: Boolean = true,
    val keyboardTheme: KeyboardThemeMode = KeyboardThemeMode.SYSTEM,
    val keyboardHeight: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
    val cursorSize: CursorSizePreset = CursorSizePreset.NORMAL,
    val trackpadCursorSpeed: Float = 1.0f,
    val trackpadScrollSpeed: Float = 1.0f,
    val trackpadHoldDelayMs: Int = 360,
    val trackpadNaturalScroll: Boolean = true,
    val trackpadPrecisionAim: Boolean = true,
    val trackpadThreeFingerGestures: Boolean = true,
    val trackpadQuickDock: Boolean = true
)

object KeyssSettings {
    private const val PREFS_NAME = "keyss_keyboard_settings"

    private const val KEY_TOUCH_VIBRATE = "touch_vibrate"
    private const val KEY_VIBRATION_STRENGTH = "vibration_strength"
    private const val KEY_TOUCH_SOUND = "touch_sound"
    private const val KEY_SOUND_VOLUME = "sound_volume"
    private const val KEY_WORD_SUGGESTIONS = "word_suggestions"
    private const val KEY_SHOW_UTILITY_BAR = "show_utility_bar"
    private const val KEY_LEARN_WORDS = "learn_typed_words"
    private const val KEY_SPLIT_KEYBOARD = "split_keyboard"
    private const val KEY_SWIPE_BACKSPACE_WORD = "swipe_backspace_word_delete"
    private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
    private const val KEY_PREVIEW_POPUP = "key_preview_popup"
    private const val KEY_SECONDARY_SYMBOLS = "show_secondary_symbols"
    private const val KEY_LONG_PRESS_DELAY = "long_press_delay_ms"
    private const val KEY_AUTO_CAP = "auto_capitalization"
    private const val KEY_SPACEBAR_SLIDE = "spacebar_cursor_slide"
    private const val KEY_KEYBOARD_THEME = "keyboard_theme"
    private const val KEY_KEYBOARD_HEIGHT = "keyboard_height"
    private const val KEY_CURSOR_SIZE = "cursor_size"
    private const val KEY_TRACKPAD_CURSOR_SPEED = "trackpad_cursor_speed"
    private const val KEY_TRACKPAD_SCROLL_SPEED = "trackpad_scroll_speed"
    private const val KEY_TRACKPAD_HOLD_DELAY = "trackpad_hold_delay_ms"
    private const val KEY_TRACKPAD_NATURAL_SCROLL = "trackpad_natural_scroll"
    private const val KEY_TRACKPAD_PRECISION_AIM = "trackpad_precision_aim"
    private const val KEY_TRACKPAD_THREE_FINGER = "trackpad_three_finger_gestures"
    private const val KEY_TRACKPAD_QUICK_DOCK = "trackpad_quick_dock"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _config = MutableStateFlow(KeyssConfig())
    val config: StateFlow<KeyssConfig> = _config

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _config.value = readFromPrefs(sp)
        }
    }

    private fun readFromPrefs(sp: SharedPreferences): KeyssConfig {
        return KeyssConfig(
            touchVibrate = sp.getBoolean(KEY_TOUCH_VIBRATE, true),
            vibrationStrength = VibrationStrength.fromKey(
                sp.getString(KEY_VIBRATION_STRENGTH, VibrationStrength.SYSTEM.key)
            ),
            touchSound = sp.getBoolean(KEY_TOUCH_SOUND, true),
            soundVolume = sp.getFloat(KEY_SOUND_VOLUME, 0.5f).coerceIn(0.1f, 1.0f),
            wordSuggestions = sp.getBoolean(KEY_WORD_SUGGESTIONS, true),
            showUtilityBar = sp.getBoolean(KEY_SHOW_UTILITY_BAR, true),
            learnTypedWords = sp.getBoolean(KEY_LEARN_WORDS, true),
            splitKeyboard = sp.getBoolean(KEY_SPLIT_KEYBOARD, false),
            swipeBackspaceWordDelete = sp.getBoolean(KEY_SWIPE_BACKSPACE_WORD, true),
            doubleSpacePeriod = sp.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true),
            keyPreviewPopup = sp.getBoolean(KEY_PREVIEW_POPUP, true),
            showSecondarySymbols = sp.getBoolean(KEY_SECONDARY_SYMBOLS, true),
            longPressDelayMs = sp.getInt(KEY_LONG_PRESS_DELAY, 300).coerceIn(200, 500),
            autoCapitalization = sp.getBoolean(KEY_AUTO_CAP, true),
            spacebarCursorSlide = sp.getBoolean(KEY_SPACEBAR_SLIDE, true),
            keyboardTheme = KeyboardThemeMode.fromKey(
                sp.getString(KEY_KEYBOARD_THEME, KeyboardThemeMode.SYSTEM.key)
            ),
            keyboardHeight = KeyboardHeightPreset.fromKey(
                sp.getString(KEY_KEYBOARD_HEIGHT, KeyboardHeightPreset.NORMAL.key)
            ),
            cursorSize = CursorSizePreset.fromKey(
                sp.getString(KEY_CURSOR_SIZE, CursorSizePreset.NORMAL.key)
            ),
            trackpadCursorSpeed = sp.getFloat(KEY_TRACKPAD_CURSOR_SPEED, 1.0f).coerceIn(0.5f, 2.0f),
            trackpadScrollSpeed = sp.getFloat(KEY_TRACKPAD_SCROLL_SPEED, 1.0f).coerceIn(0.5f, 2.0f),
            trackpadHoldDelayMs = sp.getInt(KEY_TRACKPAD_HOLD_DELAY, 360).coerceIn(250, 600),
            trackpadNaturalScroll = sp.getBoolean(KEY_TRACKPAD_NATURAL_SCROLL, true),
            trackpadPrecisionAim = sp.getBoolean(KEY_TRACKPAD_PRECISION_AIM, true),
            trackpadThreeFingerGestures = sp.getBoolean(KEY_TRACKPAD_THREE_FINGER, true),
            trackpadQuickDock = sp.getBoolean(KEY_TRACKPAD_QUICK_DOCK, true)
        )
    }

    fun update(context: Context, transform: (KeyssConfig) -> KeyssConfig) {
        init(context)
        synchronized(this) {
            val current = _config.value
            val updated = transform(current)
            if (updated == current) return
            _config.value = updated
            prefs?.edit()?.apply {
                putBoolean(KEY_TOUCH_VIBRATE, updated.touchVibrate)
                putString(KEY_VIBRATION_STRENGTH, updated.vibrationStrength.key)
                putBoolean(KEY_TOUCH_SOUND, updated.touchSound)
                putFloat(KEY_SOUND_VOLUME, updated.soundVolume)
                putBoolean(KEY_WORD_SUGGESTIONS, updated.wordSuggestions)
                putBoolean(KEY_SHOW_UTILITY_BAR, updated.showUtilityBar)
                putBoolean(KEY_LEARN_WORDS, updated.learnTypedWords)
                putBoolean(KEY_SPLIT_KEYBOARD, updated.splitKeyboard)
                putBoolean(KEY_SWIPE_BACKSPACE_WORD, updated.swipeBackspaceWordDelete)
                putBoolean(KEY_DOUBLE_SPACE_PERIOD, updated.doubleSpacePeriod)
                putBoolean(KEY_PREVIEW_POPUP, updated.keyPreviewPopup)
                putBoolean(KEY_SECONDARY_SYMBOLS, updated.showSecondarySymbols)
                putInt(KEY_LONG_PRESS_DELAY, updated.longPressDelayMs)
                putBoolean(KEY_AUTO_CAP, updated.autoCapitalization)
                putBoolean(KEY_SPACEBAR_SLIDE, updated.spacebarCursorSlide)
                putString(KEY_KEYBOARD_THEME, updated.keyboardTheme.key)
                putString(KEY_KEYBOARD_HEIGHT, updated.keyboardHeight.key)
                putString(KEY_CURSOR_SIZE, updated.cursorSize.key)
                putFloat(KEY_TRACKPAD_CURSOR_SPEED, updated.trackpadCursorSpeed)
                putFloat(KEY_TRACKPAD_SCROLL_SPEED, updated.trackpadScrollSpeed)
                putInt(KEY_TRACKPAD_HOLD_DELAY, updated.trackpadHoldDelayMs)
                putBoolean(KEY_TRACKPAD_NATURAL_SCROLL, updated.trackpadNaturalScroll)
                putBoolean(KEY_TRACKPAD_PRECISION_AIM, updated.trackpadPrecisionAim)
                putBoolean(KEY_TRACKPAD_THREE_FINGER, updated.trackpadThreeFingerGestures)
                putBoolean(KEY_TRACKPAD_QUICK_DOCK, updated.trackpadQuickDock)
                apply()
            }
        }
    }

    fun resetToDefaults(context: Context) {
        update(context) { KeyssConfig() }
    }
}
