package com.ark.keyss

import android.content.ClipboardManager
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.util.TypedValue
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import kotlin.math.roundToInt
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

class KeyssInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    companion object {
        const val KEY_PREVIEW_HEADROOM_DP = 58f
        private val SMART_PUNCT_SET = setOf(".", ",", "?", "!", ";", ":")
    }

    internal data class BackspaceCapture(
        val deletedText: String?,
        val completedWholeWord: Boolean
    )

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val viewModelStore = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val keepAliveToken = Any()

    @Volatile
    private var isServiceDestroyed = false
    private var forceHideRequested = false
    private val shadowWordBuffer = StringBuilder()
    private var shadowPreviousWord = ""
    private var justAcceptedSuggestionWithSpace = false
    private var lastSpaceTapTimeMs = 0L
    private var lastInternalEditUptimeMs = 0L
    private var clipboardManager: ClipboardManager? = null
    private val clipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!isServiceDestroyed) {
            ClipboardManagerStore.syncFromSystemClipboard(this, markAsFreshQuickPaste = true)
        }
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        isServiceDestroyed = false
        KeyssSettings.init(this)
        ClipboardManagerStore.init(this)
        EnglishWordSuggester.init(this) {
            mainHandler.post {
                if (!isServiceDestroyed) {
                    refreshSuggestions()
                }
            }
        }
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboardManager = cm
            cm?.addPrimaryClipChangedListener(clipChangedListener)
        } catch (_: Exception) {
        }
        TrackpadController.imeService = this
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        decorView?.setViewTreeLifecycleOwner(this)
        decorView?.setViewTreeViewModelStoreOwner(this)
        decorView?.setViewTreeSavedStateRegistryOwner(this)

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@KeyssInputMethodService)
            setViewTreeViewModelStoreOwner(this@KeyssInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@KeyssInputMethodService)
            setContent {
                SamsungKeyboardScreen(
                    onKeyAction = { action, ctrlActive, altActive ->
                        handleKeyAction(action, ctrlActive, altActive)
                    }
                )
            }
        }
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        if (!restarting) {
            val currentMode = TrackpadController.mode.value
            if (currentMode == KeyboardMode.EMOJI || currentMode == KeyboardMode.CLIPBOARD) {
                TrackpadController.setMode(KeyboardMode.LETTERS)
            }
            if (!TrackpadController.isKeyboardLocked.value && TrackpadController.isMinimized.value) {
                TrackpadController.setMinimized(false)
            }
        }
        TrackpadController.setImeVisible(true)
        shadowWordBuffer.setLength(0)
        shadowPreviousWord = ""
        justAcceptedSuggestionWithSpace = false
        lastSpaceTapTimeMs = 0L
        ClipboardManagerStore.syncFromSystemClipboard(
            context = this,
            markAsFreshQuickPaste = true,
            onlyMarkFreshIfChanged = true
        )
        syncEditorContext(editorInfo)
        refreshSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd
        )
        val isExternalCaretMove = newSelStart != newSelEnd ||
            (SystemClock.uptimeMillis() - lastInternalEditUptimeMs > 180L)
        if (isExternalCaretMove) {
            justAcceptedSuggestionWithSpace = false
            lastSpaceTapTimeMs = 0L
            shadowWordBuffer.setLength(0)
            shadowPreviousWord = ""
        }
        if (!TrackpadController.isImeVisible ||
            TrackpadController.isMinimized.value ||
            TrackpadController.mode.value == KeyboardMode.TRACKPAD
        ) {
            return
        }
        TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
        refreshSuggestions()
    }

    internal fun refreshEditorUiState() {
        if (isServiceDestroyed) return
        mainHandler.post {
            if (isServiceDestroyed) return@post
            TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
            refreshSuggestions()
        }
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val headroomPx = if (!TrackpadController.isMinimized.value) {
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                KEY_PREVIEW_HEADROOM_DP,
                resources.displayMetrics
            ).roundToInt()
        } else {
            0
        }
        if (headroomPx > 0) {
            if (!isFullscreenMode) {
                outInsets.contentTopInsets += headroomPx
            }
            outInsets.visibleTopInsets += headroomPx
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_VISIBLE
        }
    }

    internal fun refreshInsets() {
        mainHandler.post {
            window?.window?.decorView?.requestLayout()
        }
    }

    private fun syncEditorContext(editorInfo: EditorInfo?) {
        val imeOptions = editorInfo?.imeOptions ?: 0
        val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val actionId = if (noEnterAction) {
            EditorInfo.IME_ACTION_NONE
        } else {
            imeOptions and EditorInfo.IME_MASK_ACTION
        }
        TrackpadController.updateEditorContext(
            imeAction = actionId,
            shouldAutoCap = queryShouldAutoCap(editorInfo)
        )
    }

    private fun isSuggestionsAllowedForEditor(editorInfo: EditorInfo?): Boolean {
        if (!KeyssSettings.config.value.wordSuggestions) return false
        val info = editorInfo ?: return true
        val inputType = info.inputType
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        if (inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE ||
            inputClass == InputType.TYPE_CLASS_DATETIME
        ) {
            return false
        }
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (inputClass == InputType.TYPE_CLASS_TEXT) {
            if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_URI ||
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
            ) {
                return false
            }
        }
        return true
    }

    private fun isWordChar(ch: Char): Boolean =
        (ch in 'a'..'z') || (ch in 'A'..'Z') || ch == '\'' || ch == '_'

    private data class WordContext(
        val currentWord: String,
        val previousWord: String,
        val usedShadowFallback: Boolean
    )

    private fun readWordContext(): WordContext {
        val ic = currentInputConnection ?: return WordContext("", "", false)
        val before = try {
            ic.getTextBeforeCursor(48, 0)
        } catch (_: Exception) {
            null
        }
        if (before == null) {
            return WordContext(
                currentWord = shadowWordBuffer.toString(),
                previousWord = shadowPreviousWord,
                usedShadowFallback = true
            )
        }

        val after = try {
            ic.getTextAfterCursor(1, 0)
        } catch (_: Exception) {
            null
        }
        // If caret is in the middle of an existing word, do not suggest partial replacements
        if (!after.isNullOrEmpty() && (after[0].isLetter() || after[0] == '_')) {
            return WordContext("", "", false)
        }

        if (before.isEmpty()) {
            return WordContext("", "", false)
        }

        val len = before.length
        var i = len - 1
        if (isWordChar(before[i])) {
            while (i >= 0 && isWordChar(before[i])) {
                i--
            }
            // Skip URL/email/number-prefixed contexts like http://foo, a@b, 123abc
            if (i >= 0) {
                val boundary = before[i]
                if (boundary == '/' || boundary == '@' || boundary.isDigit()) {
                    return WordContext("", "", false)
                }
            }
            val current = before.subSequence(i + 1, len).toString().trimStart('\'')
            return WordContext(currentWord = current, previousWord = "", usedShadowFallback = false)
        }

        // Caret is right after whitespace -> extract previous English word for next-word bigrams
        if (before[i] == ' ') {
            while (i >= 0 && before[i] == ' ') {
                i--
            }
            val prevEnd = i + 1
            while (i >= 0 && isWordChar(before[i])) {
                i--
            }
            val prev = if (prevEnd > i + 1) {
                before.subSequence(i + 1, prevEnd).toString().trim('\'')
            } else {
                ""
            }
            return WordContext(currentWord = "", previousWord = prev, usedShadowFallback = false)
        }

        return WordContext("", "", false)
    }

    internal fun refreshSuggestions() {
        if (TrackpadController.mode.value == KeyboardMode.TRACKPAD || TrackpadController.isMinimized.value) {
            return
        }
        if (!isSuggestionsAllowedForEditor(currentInputEditorInfo)) {
            TrackpadController.updateSuggestions(emptyList())
            return
        }
        val ctx = readWordContext()
        val list = EnglishWordSuggester.suggest(
            currentWord = ctx.currentWord,
            previousWord = ctx.previousWord,
            limit = 3
        )
        TrackpadController.updateSuggestions(list)
    }

    internal fun acceptSuggestion(word: String) {
        val ic = currentInputConnection ?: return
        val ctx = readWordContext()
        val toDelete = ctx.currentWord.length
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()

        var insertedSpace = false
        ic.beginBatchEdit()
        try {
            if (toDelete > 0) {
                if (ctx.usedShadowFallback) {
                    repeat(toDelete) {
                        sendHardwareKey(ic, KeyEvent.KEYCODE_DEL, 0)
                    }
                } else {
                    ic.deleteSurroundingText(toDelete, 0)
                }
            }
            val after = try {
                ic.getTextAfterCursor(1, 0)
            } catch (_: Exception) {
                null
            }
            insertedSpace = after.isNullOrEmpty() || !after[0].isWhitespace()
            ic.commitText(if (insertedSpace) "$word " else word, 1)
        } finally {
            ic.endBatchEdit()
        }

        shadowWordBuffer.setLength(0)
        shadowPreviousWord = word
        justAcceptedSuggestionWithSpace = insertedSpace
        lastSpaceTapTimeMs = if (insertedSpace) SystemClock.uptimeMillis() else 0L
        if (isSuggestionsAllowedForEditor(currentInputEditorInfo)) {
            EnglishWordSuggester.recordTypedWord(this, word)
        }
        TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
        refreshSuggestions()
    }

    internal fun backspaceOneAndCapture(): BackspaceCapture {
        val ic = currentInputConnection ?: return BackspaceCapture(null, false)
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()
        justAcceptedSuggestionWithSpace = false
        lastSpaceTapTimeMs = 0L

        val selected = try {
            ic.getSelectedText(0)
        } catch (_: Exception) {
            null
        }
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            shadowWordBuffer.setLength(0)
            shadowPreviousWord = ""
            TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
            refreshSuggestions()
            return BackspaceCapture(deletedText = selected.toString(), completedWholeWord = true)
        }

        val before = try {
            ic.getTextBeforeCursor(2, 0)
        } catch (_: Exception) {
            null
        }

        sendHardwareKey(ic, KeyEvent.KEYCODE_DEL, 0)
        if (shadowWordBuffer.isNotEmpty()) {
            shadowWordBuffer.deleteCharAt(shadowWordBuffer.length - 1)
        }
        shadowPreviousWord = ""
        TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
        refreshSuggestions()

        if (before.isNullOrEmpty()) {
            return BackspaceCapture(deletedText = null, completedWholeWord = false)
        }
        val lastChar = before[before.length - 1]
        // Avoid capturing partial UTF-16 surrogates / ZWJ emoji sequences
        if (lastChar.code >= 0x0080 &&
            (Character.isLowSurrogate(lastChar) ||
                Character.isHighSurrogate(lastChar) ||
                lastChar == '\uFE0F' ||
                lastChar == '\u200D')
        ) {
            return BackspaceCapture(deletedText = null, completedWholeWord = true)
        }
        val deletedStr = lastChar.toString()
        val isWordEndBoundary = lastChar == '\n' ||
            (!lastChar.isWhitespace() && (before.length == 1 || before[before.length - 2].isWhitespace()))
        return BackspaceCapture(deletedText = deletedStr, completedWholeWord = isWordEndBoundary)
    }

    internal fun deletePreviousWord(): String? {
        val ic = currentInputConnection ?: return null
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()
        justAcceptedSuggestionWithSpace = false
        lastSpaceTapTimeMs = 0L

        val selected = try {
            ic.getSelectedText(0)
        } catch (_: Exception) {
            null
        }
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            shadowWordBuffer.setLength(0)
            shadowPreviousWord = ""
            refreshSuggestions()
            return selected.toString()
        }

        val before = try {
            ic.getTextBeforeCursor(120, 0)
        } catch (_: Exception) {
            null
        }
        if (before == null) {
            sendHardwareKey(ic, KeyEvent.KEYCODE_DEL, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
            shadowWordBuffer.setLength(0)
            shadowPreviousWord = ""
            refreshSuggestions()
            return ""
        }
        if (before.isEmpty()) return null

        var i = before.length - 1
        // Consume trailing horizontal spaces first
        while (i >= 0 && before[i] == ' ') {
            i--
        }
        if (i < 0) {
            val deleted = before.toString()
            ic.deleteSurroundingText(before.length, 0)
            shadowWordBuffer.setLength(0)
            shadowPreviousWord = ""
            refreshSuggestions()
            return deleted
        }
        if (before[i] == '\n') {
            val deleteCount = before.length - i
            val deleted = before.subSequence(i, before.length).toString()
            ic.deleteSurroundingText(deleteCount, 0)
            shadowWordBuffer.setLength(0)
            shadowPreviousWord = ""
            refreshSuggestions()
            return deleted
        }
        val targetIsWord = before[i].isLetterOrDigit() || before[i] == '\'' || before[i] == '_'
        if (targetIsWord) {
            while (i >= 0 && (before[i].isLetterOrDigit() || before[i] == '\'' || before[i] == '_')) {
                i--
            }
        } else {
            while (i >= 0 && !before[i].isLetterOrDigit() && !before[i].isWhitespace()) {
                i--
            }
        }
        val startIdx = i + 1
        val deleteCount = before.length - startIdx
        if (deleteCount <= 0) return null
        val deletedText = before.subSequence(startIdx, before.length).toString()
        ic.deleteSurroundingText(deleteCount, 0)
        shadowWordBuffer.setLength(0)
        shadowPreviousWord = ""
        TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
        refreshSuggestions()
        return deletedText
    }

    internal fun commitDirectText(text: String) {
        val ic = currentInputConnection ?: return
        if (text.isEmpty()) return
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()
        justAcceptedSuggestionWithSpace = false
        ic.commitText(text, 1)
        shadowWordBuffer.setLength(0)
        shadowPreviousWord = ""
        TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
        refreshSuggestions()
    }

    private fun isProseFieldForDoubleSpace(): Boolean {
        val info = currentInputEditorInfo ?: return false
        val inputType = info.inputType
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        if (inputClass != InputType.TYPE_CLASS_TEXT) return false
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_URI ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
        ) {
            return false
        }
        // Only enable in fields that do NOT explicitly disable suggestions/auto-correct (keeps SQL/code clean)
        if ((inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0) return false
        return true
    }

    private fun recordCompletedWordBeforeBoundary() {
        if (!KeyssSettings.config.value.learnTypedWords) return
        if (!isSuggestionsAllowedForEditor(currentInputEditorInfo)) return
        val ctx = readWordContext()
        if (ctx.currentWord.length >= 2) {
            EnglishWordSuggester.recordTypedWord(this, ctx.currentWord)
        }
    }

    private fun queryShouldAutoCap(editorInfo: EditorInfo?): Boolean {
        if (!KeyssSettings.config.value.autoCapitalization) return false
        val info = editorInfo ?: return false
        val inputType = info.inputType
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        if (inputClass != InputType.TYPE_CLASS_TEXT) return false
        val capFlags = inputType and (
            InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or
                InputType.TYPE_TEXT_FLAG_CAP_WORDS or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            )
        if (capFlags == 0) return false
        val ic = currentInputConnection ?: return false
        return try {
            ic.getCursorCapsMode(inputType) != 0
        } catch (_: Exception) {
            false
        }
    }

    override fun onEvaluateInputViewShown(): Boolean {
        if (TrackpadController.isKeyboardLocked.value && !TrackpadController.isSettingsOpen) {
            return true
        }
        return super.onEvaluateInputViewShown()
    }

    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean {
        if (TrackpadController.isKeyboardLocked.value && !TrackpadController.isSettingsOpen) {
            return true
        }
        return super.onShowInputRequested(flags, configChange)
    }

    internal fun hideForSettings() {
        mainHandler.removeCallbacksAndMessages(keepAliveToken)
        mainHandler.post {
            if (isServiceDestroyed) return@post
            try {
                requestHideSelf(0)
                super.hideWindow()
            } catch (_: Exception) {
            }
        }
    }

    override fun hideWindow() {
        if (TrackpadController.isSettingsOpen) {
            mainHandler.removeCallbacksAndMessages(keepAliveToken)
            TrackpadController.setImeVisible(false)
            super.hideWindow()
            return
        }
        if (TrackpadController.isKeyboardLocked.value && !forceHideRequested) {
            keepImeWindowAlive(reapplyShift = true)
            return
        }
        mainHandler.removeCallbacksAndMessages(keepAliveToken)
        forceHideRequested = false
        TrackpadController.setKeyboardLocked(false)
        TrackpadController.setImeVisible(false)
        super.hideWindow()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        if (TrackpadController.isSettingsOpen) {
            mainHandler.removeCallbacksAndMessages(keepAliveToken)
            super.onFinishInputView(finishingInput)
            TrackpadController.setImeVisible(false)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            return
        }
        if (TrackpadController.isKeyboardLocked.value && !forceHideRequested) {
            keepImeWindowAlive(reapplyShift = true)
            return
        }
        super.onFinishInputView(finishingInput)
        TrackpadController.setImeVisible(false)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }

    private fun showSelfLocked() {
        try {
            showWindow(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                requestShowSelf(0)
            }
        } catch (_: Exception) {
        }
    }

    internal fun keepImeWindowAlive(reapplyShift: Boolean = false) {
        if (isServiceDestroyed || TrackpadController.isSettingsOpen) return
        mainHandler.removeCallbacksAndMessages(keepAliveToken)
        showSelfLocked()
        val now = SystemClock.uptimeMillis()
        mainHandler.postAtTime({
            if (!isServiceDestroyed &&
                !TrackpadController.isSettingsOpen &&
                TrackpadController.isKeyboardLocked.value &&
                !forceHideRequested
            ) {
                showSelfLocked()
            }
        }, keepAliveToken, now + 60L)
        if (reapplyShift) {
            mainHandler.postAtTime({
                if (!isServiceDestroyed &&
                    !TrackpadController.isSettingsOpen &&
                    TrackpadController.isKeyboardLocked.value &&
                    !forceHideRequested
                ) {
                    showSelfLocked()
                    if (TrackpadController.uiMovedToTop.value) {
                        TrackpadController.reapplyMoveUiToTop()
                    }
                }
            }, keepAliveToken, now + 200L)
        }
    }

    override fun onDestroy() {
        isServiceDestroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        try {
            clipboardManager?.removePrimaryClipChangedListener(clipChangedListener)
        } catch (_: Exception) {
        }
        clipboardManager = null
        if (TrackpadController.imeService === this) {
            TrackpadController.imeService = null
        }
        if (!TrackpadController.isKeyboardLocked.value) {
            TrackpadController.hideCursor()
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
        super.onDestroy()
    }

    internal fun dispatchFromController(action: KeyAction, ctrlActive: Boolean, altActive: Boolean) {
        handleKeyAction(action, ctrlActive, altActive)
    }

    internal fun sendBrowserBack(): Boolean {
        val ic: InputConnection = currentInputConnection ?: return false
        sendHardwareKey(ic, KeyEvent.KEYCODE_BACK, 0)
        return true
    }

    internal fun sendBrowserForward() {
        val ic: InputConnection = currentInputConnection ?: return
        sendHardwareKey(ic, KeyEvent.KEYCODE_FORWARD, 0)
    }

    internal fun performTextSelectionByDelta(dxPx: Float, dyPx: Float) {
        val density = resources.displayMetrics.density
        val charWidthPx = 8.25f * density
        val lineHeightPx = 18.1f * density

        val lineSteps = kotlin.math.round(dyPx / lineHeightPx).toInt()
        val charSteps = kotlin.math.round(dxPx / charWidthPx).toInt()
        if (lineSteps == 0 && charSteps == 0) return

        val ic: InputConnection = currentInputConnection ?: return
        val shiftMeta = KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        val now = SystemClock.uptimeMillis()

        ic.sendKeyEvent(
            KeyEvent(
                now,
                now,
                KeyEvent.ACTION_DOWN,
                KeyEvent.KEYCODE_SHIFT_LEFT,
                0,
                shiftMeta,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )

        if (lineSteps != 0) {
            val lineKey = if (lineSteps > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
            val count = kotlin.math.abs(lineSteps).coerceAtMost(120)
            repeat(count) {
                sendHardwareKey(ic, lineKey, shiftMeta)
            }
            // Snap to start of top line when selecting upward, or end of bottom line when selecting downward,
            // so short starting lines (like `);`) never wrap `Shift + Left/Right` onto adjacent lines.
            if (lineSteps < 0 && dxPx <= charWidthPx * 2f) {
                sendHardwareKey(ic, KeyEvent.KEYCODE_MOVE_HOME, shiftMeta)
            } else if (lineSteps > 0 && dxPx >= -charWidthPx * 2f) {
                sendHardwareKey(ic, KeyEvent.KEYCODE_MOVE_END, shiftMeta)
            } else if (charSteps != 0) {
                val charKey = if (charSteps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                val cCount = kotlin.math.abs(charSteps).coerceAtMost(200)
                repeat(cCount) {
                    sendHardwareKey(ic, charKey, shiftMeta)
                }
            }
        } else if (charSteps != 0) {
            val charKey = if (charSteps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
            val count = kotlin.math.abs(charSteps).coerceAtMost(200)
            repeat(count) {
                sendHardwareKey(ic, charKey, shiftMeta)
            }
        }

        val endTime = SystemClock.uptimeMillis()
        ic.sendKeyEvent(
            KeyEvent(
                now,
                endTime,
                KeyEvent.ACTION_UP,
                KeyEvent.KEYCODE_SHIFT_LEFT,
                0,
                0,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
    }

    private fun handleKeyAction(action: KeyAction, ctrlActive: Boolean, altActive: Boolean) {
        val ic: InputConnection = currentInputConnection ?: return
        val shiftActive = (TrackpadController.mode.value == KeyboardMode.SYMBOLS_2 &&
            TrackpadController.isTrackpadShiftActive.value)
        val metaState = buildMetaState(ctrlActive, altActive, shiftActive)

        when (action) {
            is KeyAction.CommitText -> {
                lastInternalEditUptimeMs = SystemClock.uptimeMillis()
                if ((ctrlActive || altActive) && action.text.length == 1) {
                    val keyCode = charToKeyCode(action.text[0])
                    if (keyCode != null) {
                        sendHardwareKey(ic, keyCode, metaState)
                        shadowWordBuffer.setLength(0)
                        shadowPreviousWord = ""
                        justAcceptedSuggestionWithSpace = false
                        lastSpaceTapTimeMs = 0L
                        refreshSuggestions()
                        return
                    }
                }

                // 1) Smart punctuation after accepting a word suggestion ("keyboard " + "," -> "keyboard, ")
                if (justAcceptedSuggestionWithSpace && action.text in SMART_PUNCT_SET) {
                    justAcceptedSuggestionWithSpace = false
                    lastSpaceTapTimeMs = 0L
                    val before = try {
                        ic.getTextBeforeCursor(2, 0)
                    } catch (_: Exception) {
                        null
                    }
                    if (before != null && before.endsWith(" ")) {
                        ic.beginBatchEdit()
                        try {
                            ic.deleteSurroundingText(1, 0)
                            ic.commitText("${action.text} ", 1)
                        } finally {
                            ic.endBatchEdit()
                        }
                        shadowWordBuffer.setLength(0)
                        shadowPreviousWord = ""
                        TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
                        refreshSuggestions()
                        return
                    }
                }

                // 2) Double-space for period (". ") in prose fields
                if (action.text == " ") {
                    val now = SystemClock.uptimeMillis()
                    if (KeyssSettings.config.value.doubleSpacePeriod &&
                        isProseFieldForDoubleSpace() &&
                        lastSpaceTapTimeMs > 0L &&
                        now - lastSpaceTapTimeMs <= 420L
                    ) {
                        val before = try {
                            ic.getTextBeforeCursor(3, 0)
                        } catch (_: Exception) {
                            null
                        }
                        if (before != null &&
                            before.length >= 2 &&
                            before[before.length - 1] == ' ' &&
                            before[before.length - 2].isLetterOrDigit()
                        ) {
                            ic.beginBatchEdit()
                            try {
                                ic.deleteSurroundingText(1, 0)
                                ic.commitText(". ", 1)
                            } finally {
                                ic.endBatchEdit()
                            }
                            justAcceptedSuggestionWithSpace = false
                            lastSpaceTapTimeMs = 0L
                            shadowWordBuffer.setLength(0)
                            shadowPreviousWord = ""
                            TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
                            refreshSuggestions()
                            return
                        }
                    }
                    // Record the just-finished word for personal learned dictionary BEFORE inserting space
                    recordCompletedWordBeforeBoundary()
                    lastSpaceTapTimeMs = now
                } else {
                    if (action.text.length == 1 && !isWordChar(action.text[0])) {
                        recordCompletedWordBeforeBoundary()
                    }
                    lastSpaceTapTimeMs = 0L
                }

                justAcceptedSuggestionWithSpace = false
                ic.commitText(action.text, 1)
                if (action.text.length == 1 && isWordChar(action.text[0])) {
                    shadowWordBuffer.append(action.text[0])
                    shadowPreviousWord = ""
                } else if (action.text == " ") {
                    shadowPreviousWord = shadowWordBuffer.toString()
                    shadowWordBuffer.setLength(0)
                    TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
                } else {
                    shadowWordBuffer.setLength(0)
                    shadowPreviousWord = ""
                }
                refreshSuggestions()
            }
            is KeyAction.EditCommand -> {
                lastInternalEditUptimeMs = SystemClock.uptimeMillis()
                justAcceptedSuggestionWithSpace = false
                lastSpaceTapTimeMs = 0L
                val ctrlMeta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
                val ctrlShiftMeta = ctrlMeta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
                fun tryContextMenu(id: Int): Boolean = try {
                    ic.performContextMenuAction(id)
                } catch (_: Exception) {
                    false
                }
                when (action.command) {
                    EditCommandType.COPY -> {
                        if (!tryContextMenu(android.R.id.copy)) {
                            sendHardwareKey(ic, KeyEvent.KEYCODE_C, ctrlMeta)
                        }
                        mainHandler.postDelayed({
                            if (!isServiceDestroyed) {
                                ClipboardManagerStore.syncFromSystemClipboard(
                                    context = this,
                                    markAsFreshQuickPaste = true,
                                    onlyMarkFreshIfChanged = true
                                )
                            }
                        }, 90L)
                    }
                    EditCommandType.CUT -> {
                        if (!tryContextMenu(android.R.id.cut)) {
                            sendHardwareKey(ic, KeyEvent.KEYCODE_X, ctrlMeta)
                        }
                        mainHandler.postDelayed({
                            if (!isServiceDestroyed) {
                                ClipboardManagerStore.syncFromSystemClipboard(
                                    context = this,
                                    markAsFreshQuickPaste = true,
                                    onlyMarkFreshIfChanged = true
                                )
                            }
                        }, 90L)
                    }
                    EditCommandType.PASTE -> {
                        if (!tryContextMenu(android.R.id.paste)) {
                            sendHardwareKey(ic, KeyEvent.KEYCODE_V, ctrlMeta)
                        }
                    }
                    EditCommandType.SELECT_ALL -> {
                        if (!tryContextMenu(android.R.id.selectAll)) {
                            sendHardwareKey(ic, KeyEvent.KEYCODE_A, ctrlMeta)
                        }
                    }
                    EditCommandType.UNDO -> {
                        if (!tryContextMenu(android.R.id.undo)) {
                            sendHardwareKey(ic, KeyEvent.KEYCODE_Z, ctrlMeta)
                        }
                    }
                    EditCommandType.REDO -> {
                        if (!tryContextMenu(android.R.id.redo)) {
                            sendHardwareKey(ic, KeyEvent.KEYCODE_Z, ctrlShiftMeta)
                        }
                    }
                }
                shadowWordBuffer.setLength(0)
                shadowPreviousWord = ""
                refreshSuggestions()
            }
            is KeyAction.Backspace -> {
                lastInternalEditUptimeMs = SystemClock.uptimeMillis()
                justAcceptedSuggestionWithSpace = false
                lastSpaceTapTimeMs = 0L
                val selected = if (metaState == 0) {
                    try {
                        ic.getSelectedText(0)
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
                if (!selected.isNullOrEmpty()) {
                    ic.commitText("", 1)
                    shadowWordBuffer.setLength(0)
                } else {
                    sendHardwareKey(ic, KeyEvent.KEYCODE_DEL, metaState)
                    if (shadowWordBuffer.isNotEmpty()) {
                        shadowWordBuffer.deleteCharAt(shadowWordBuffer.length - 1)
                    }
                }
                shadowPreviousWord = ""
                TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
                refreshSuggestions()
            }
            is KeyAction.Enter -> {
                lastInternalEditUptimeMs = SystemClock.uptimeMillis()
                recordCompletedWordBeforeBoundary()
                justAcceptedSuggestionWithSpace = false
                lastSpaceTapTimeMs = 0L
                val editorInfo = currentInputEditorInfo
                val imeOptions = editorInfo?.imeOptions ?: 0
                val actionId = imeOptions and EditorInfo.IME_MASK_ACTION
                val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

                if (metaState == 0 && !noEnterAction && actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
                    ic.performEditorAction(actionId)
                } else {
                    sendHardwareKey(ic, KeyEvent.KEYCODE_ENTER, metaState)
                }
                shadowWordBuffer.setLength(0)
                shadowPreviousWord = ""
                TrackpadController.updateAutoCaps(queryShouldAutoCap(currentInputEditorInfo))
                refreshSuggestions()
            }
            is KeyAction.SendKeyEvent -> {
                lastInternalEditUptimeMs = SystemClock.uptimeMillis()
                justAcceptedSuggestionWithSpace = false
                lastSpaceTapTimeMs = 0L
                val now = SystemClock.uptimeMillis()
                if (shiftActive) {
                    ic.sendKeyEvent(
                        KeyEvent(
                            now,
                            now,
                            KeyEvent.ACTION_DOWN,
                            KeyEvent.KEYCODE_SHIFT_LEFT,
                            0,
                            metaState,
                            KeyCharacterMap.VIRTUAL_KEYBOARD,
                            0,
                            KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
                        )
                    )
                }
                sendHardwareKey(ic, action.keyCode, metaState)
                if (shiftActive) {
                    ic.sendKeyEvent(
                        KeyEvent(
                            now,
                            SystemClock.uptimeMillis(),
                            KeyEvent.ACTION_UP,
                            KeyEvent.KEYCODE_SHIFT_LEFT,
                            0,
                            metaState and (KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON).inv(),
                            KeyCharacterMap.VIRTUAL_KEYBOARD,
                            0,
                            KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
                        )
                    )
                }
                shadowWordBuffer.setLength(0)
                shadowPreviousWord = ""
                refreshSuggestions()
            }
            is KeyAction.ToggleCtrl -> {
                sendModifierKeyTap(ic, KeyEvent.KEYCODE_CTRL_LEFT, metaState)
            }
            is KeyAction.ToggleAlt -> {
                sendModifierKeyTap(ic, KeyEvent.KEYCODE_ALT_LEFT, metaState)
            }
            is KeyAction.ChooseInputMethod -> {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            }
            is KeyAction.HideKeyboard -> {
                forceHideRequested = true
                TrackpadController.setKeyboardLocked(false)
                requestHideSelf(0)
                hideWindow()
            }
            is KeyAction.NoOp,
            is KeyAction.Shift,
            is KeyAction.ToggleShiftModifier,
            is KeyAction.SwitchMode,
            is KeyAction.OpenTrackpad,
            is KeyAction.OpenEmoji,
            is KeyAction.OpenClipboard,
            is KeyAction.ToggleMoveUiToTop -> {
                // Handled inside UI state
            }
        }
    }

    private fun buildMetaState(
        ctrlActive: Boolean,
        altActive: Boolean,
        shiftActive: Boolean = false
    ): Int {
        var meta = 0
        if (ctrlActive) {
            meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        }
        if (altActive) {
            meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        }
        if (shiftActive) {
            meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        }
        return meta
    }

    private fun charToKeyCode(ch: Char): Int? {
        val lower = if (ch in 'A'..'Z') (ch.code + 32).toChar() else ch
        return when (lower) {
            in 'a'..'z' -> KeyEvent.KEYCODE_A + (lower - 'a')
            in '0'..'9' -> KeyEvent.KEYCODE_0 + (lower - '0')
            ' ' -> KeyEvent.KEYCODE_SPACE
            '-' -> KeyEvent.KEYCODE_MINUS
            '=' -> KeyEvent.KEYCODE_EQUALS
            '[' -> KeyEvent.KEYCODE_LEFT_BRACKET
            ']' -> KeyEvent.KEYCODE_RIGHT_BRACKET
            '\\' -> KeyEvent.KEYCODE_BACKSLASH
            ';' -> KeyEvent.KEYCODE_SEMICOLON
            '\'' -> KeyEvent.KEYCODE_APOSTROPHE
            '/' -> KeyEvent.KEYCODE_SLASH
            ',' -> KeyEvent.KEYCODE_COMMA
            '.' -> KeyEvent.KEYCODE_PERIOD
            '`' -> KeyEvent.KEYCODE_GRAVE
            else -> null
        }
    }

    private fun sendModifierKeyTap(ic: InputConnection, keyCode: Int, metaState: Int) {
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(
            KeyEvent(
                now,
                now,
                KeyEvent.ACTION_DOWN,
                keyCode,
                0,
                metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
        ic.sendKeyEvent(
            KeyEvent(
                now,
                SystemClock.uptimeMillis(),
                KeyEvent.ACTION_UP,
                keyCode,
                0,
                metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
    }

    private fun sendHardwareKey(ic: InputConnection, keyCode: Int, metaState: Int = 0) {
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(
            KeyEvent(
                now,
                now,
                KeyEvent.ACTION_DOWN,
                keyCode,
                0,
                metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
        ic.sendKeyEvent(
            KeyEvent(
                now,
                SystemClock.uptimeMillis(),
                KeyEvent.ACTION_UP,
                keyCode,
                0,
                metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
    }
}
