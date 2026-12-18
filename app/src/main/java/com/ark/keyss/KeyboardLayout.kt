package com.ark.keyss

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import java.util.Locale

enum class KeyboardMode {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2,
    TRACKPAD,
    EMOJI,
    CLIPBOARD
}

enum class ShiftState {
    OFF,
    ON,
    CAPS_LOCK
}

enum class EditCommandType {
    COPY,
    PASTE,
    CUT,
    UNDO,
    REDO,
    SELECT_ALL
}

enum class KeyIcon {
    NONE,
    SHIFT_OFF,
    SHIFT_ON,
    SHIFT_CAPS_LOCK,
    SHIFT_MODIFIER,
    BACKSPACE,
    ENTER_RETURN,
    ENTER_SEARCH,
    ENTER_GO,
    ENTER_SEND,
    ENTER_NEXT,
    ENTER_DONE,
    HIDE_KEYBOARD,
    MOVE_UI_TOP,
    IME_PICKER,
    ARROW_UP,
    ARROW_DOWN,
    ARROW_LEFT,
    ARROW_RIGHT
}

sealed class KeyAction {
    data object NoOp : KeyAction()
    data class CommitText(val text: String) : KeyAction()
    data class SendKeyEvent(val keyCode: Int) : KeyAction()
    data class EditCommand(val command: EditCommandType) : KeyAction()
    data object Shift : KeyAction()
    data object ToggleShiftModifier : KeyAction()
    data object ToggleCtrl : KeyAction()
    data object ToggleAlt : KeyAction()
    data object ChooseInputMethod : KeyAction()
    data object HideKeyboard : KeyAction()
    data object ToggleMoveUiToTop : KeyAction()
    data object OpenTrackpad : KeyAction()
    data object OpenEmoji : KeyAction()
    data object OpenClipboard : KeyAction()
    data object Backspace : KeyAction()
    data object Enter : KeyAction()
    data class SwitchMode(val mode: KeyboardMode) : KeyAction()
}

data class KeySpec(
    val label: String,
    val action: KeyAction,
    val weight: Float = 1f,
    val isFunctional: Boolean = false,
    val isRepeatable: Boolean = false,
    val isAccent: Boolean = false,
    val isActiveModifier: Boolean = false,
    val longPressAction: KeyAction? = null,
    val subLabel: String? = null,
    val icon: KeyIcon = KeyIcon.NONE,
    val isSpacebar: Boolean = false,
    val isSplitGap: Boolean = false,
    val popupChars: List<String>? = null
)

object SamsungLayouts {

    val periodPopupChars: List<String> = listOf(".", ",", "?", "!", ";", ":", "_", "-", "/")

    private fun gap(weight: Float) = KeySpec(
        label = "",
        action = KeyAction.NoOp,
        weight = weight,
        isSplitGap = true
    )

    private fun enterIconForImeAction(imeAction: Int): KeyIcon = when (imeAction) {
        EditorInfo.IME_ACTION_SEARCH -> KeyIcon.ENTER_SEARCH
        EditorInfo.IME_ACTION_GO -> KeyIcon.ENTER_GO
        EditorInfo.IME_ACTION_SEND -> KeyIcon.ENTER_SEND
        EditorInfo.IME_ACTION_NEXT -> KeyIcon.ENTER_NEXT
        EditorInfo.IME_ACTION_DONE -> KeyIcon.ENTER_DONE
        else -> KeyIcon.ENTER_RETURN
    }

    val numberRow: List<KeySpec> = listOf(
        KeySpec("1", KeyAction.CommitText("1")),
        KeySpec("2", KeyAction.CommitText("2")),
        KeySpec("3", KeyAction.CommitText("3")),
        KeySpec("4", KeyAction.CommitText("4")),
        KeySpec("5", KeyAction.CommitText("5")),
        KeySpec("6", KeyAction.CommitText("6")),
        KeySpec("7", KeyAction.CommitText("7")),
        KeySpec("8", KeyAction.CommitText("8")),
        KeySpec("9", KeyAction.CommitText("9")),
        KeySpec("0", KeyAction.CommitText("0"))
    )

    fun lettersRows(
        shiftState: ShiftState,
        imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED,
        showSubLabels: Boolean = true,
        isSplit: Boolean = false
    ): List<List<KeySpec>> {
        val isUpper = shiftState != ShiftState.OFF
        fun c(ch: String, sub: String? = null): KeySpec {
            val out = if (isUpper) ch.uppercase(Locale.ROOT) else ch.lowercase(Locale.ROOT)
            return KeySpec(
                label = out,
                action = KeyAction.CommitText(out),
                subLabel = if (showSubLabels) sub else null
            )
        }

        val shiftIcon = when (shiftState) {
            ShiftState.OFF -> KeyIcon.SHIFT_OFF
            ShiftState.ON -> KeyIcon.SHIFT_ON
            ShiftState.CAPS_LOCK -> KeyIcon.SHIFT_CAPS_LOCK
        }

        val shiftKey = KeySpec(
            label = "Shift",
            action = KeyAction.Shift,
            weight = if (isSplit) 1.3f else 1.5f,
            isFunctional = true,
            isAccent = shiftState == ShiftState.CAPS_LOCK,
            icon = shiftIcon
        )
        val backspaceKey = KeySpec(
            label = "⌫",
            action = KeyAction.Backspace,
            weight = if (isSplit) 1.4f else 1.5f,
            isFunctional = true,
            isRepeatable = true,
            icon = KeyIcon.BACKSPACE
        )
        val symbolsKey = KeySpec(
            label = "!#1",
            action = KeyAction.SwitchMode(KeyboardMode.SYMBOLS_1),
            weight = if (isSplit) 1.3f else 1.4f,
            isFunctional = true
        )
        val hideKey = KeySpec(
            label = "⌄",
            action = KeyAction.HideKeyboard,
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            icon = KeyIcon.HIDE_KEYBOARD
        )
        val commaKey = KeySpec(
            label = ",",
            action = KeyAction.CommitText(","),
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            longPressAction = KeyAction.OpenEmoji,
            subLabel = if (showSubLabels) "☺" else null
        )
        val periodKey = KeySpec(
            label = ".",
            action = KeyAction.CommitText("."),
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            popupChars = periodPopupChars
        )
        val enterKey = KeySpec(
            label = "↵",
            action = KeyAction.Enter,
            weight = if (isSplit) 1.75f else 1.4f,
            isFunctional = true,
            isAccent = true,
            icon = enterIconForImeAction(imeAction)
        )

        if (isSplit) {
            return listOf(
                listOf(
                    c("q", "1"), c("w", "2"), c("e", "3"), c("r", "4"), c("t", "5"),
                    gap(1.8f),
                    c("y", "6"), c("u", "7"), c("i", "8"), c("o", "9"), c("p", "0")
                ),
                listOf(
                    c("a", "@"), c("s", "#"), c("d", "$"), c("f", "_"), c("g", "&"),
                    gap(2.2f),
                    c("h", "-"), c("j", "+"), c("k", "("), c("l", ")"),
                    gap(0.6f)
                ),
                listOf(
                    shiftKey, c("z", "*"), c("x", "\""), c("c", "'"), c("v", ":"),
                    gap(2.1f),
                    c("b", ";"), c("n", "!"), c("m", "?"), backspaceKey
                ),
                listOf(
                    symbolsKey,
                    hideKey,
                    commaKey,
                    KeySpec(
                        label = "English",
                        action = KeyAction.CommitText(" "),
                        weight = 2.1f,
                        longPressAction = KeyAction.OpenTrackpad,
                        isSpacebar = true
                    ),
                    gap(1.6f),
                    KeySpec(
                        label = "Space",
                        action = KeyAction.CommitText(" "),
                        weight = 2.2f,
                        longPressAction = KeyAction.OpenTrackpad,
                        isSpacebar = true
                    ),
                    periodKey,
                    enterKey
                )
            )
        }

        return listOf(
            listOf(
                c("q", "1"), c("w", "2"), c("e", "3"), c("r", "4"), c("t", "5"),
                c("y", "6"), c("u", "7"), c("i", "8"), c("o", "9"), c("p", "0")
            ),
            listOf(
                c("a", "@"), c("s", "#"), c("d", "$"), c("f", "_"), c("g", "&"),
                c("h", "-"), c("j", "+"), c("k", "("), c("l", ")")
            ),
            listOf(
                shiftKey,
                c("z", "*"), c("x", "\""), c("c", "'"), c("v", ":"),
                c("b", ";"), c("n", "!"), c("m", "?"),
                backspaceKey
            ),
            listOf(
                symbolsKey,
                hideKey,
                commaKey,
                KeySpec(
                    label = "English",
                    action = KeyAction.CommitText(" "),
                    weight = 3.7f,
                    longPressAction = KeyAction.OpenTrackpad,
                    isSpacebar = true
                ),
                periodKey,
                enterKey
            )
        )
    }

    fun symbolsPage1Rows(
        imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED,
        isSplit: Boolean = false
    ): List<List<KeySpec>> {
        fun s(ch: String) = KeySpec(ch, KeyAction.CommitText(ch))
        val page2Key = KeySpec(
            label = "1/2",
            action = KeyAction.SwitchMode(KeyboardMode.SYMBOLS_2),
            weight = if (isSplit) 1.3f else 1.5f,
            isFunctional = true
        )
        val backspaceKey = KeySpec(
            label = "⌫",
            action = KeyAction.Backspace,
            weight = if (isSplit) 1.4f else 1.5f,
            isFunctional = true,
            isRepeatable = true,
            icon = KeyIcon.BACKSPACE
        )
        val abcKey = KeySpec(
            label = "ABC",
            action = KeyAction.SwitchMode(KeyboardMode.LETTERS),
            weight = if (isSplit) 1.3f else 1.4f,
            isFunctional = true
        )
        val hideKey = KeySpec(
            label = "⌄",
            action = KeyAction.HideKeyboard,
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            icon = KeyIcon.HIDE_KEYBOARD
        )
        val commaKey = KeySpec(
            label = ",",
            action = KeyAction.CommitText(","),
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            longPressAction = KeyAction.OpenEmoji
        )
        val periodKey = KeySpec(
            label = ".",
            action = KeyAction.CommitText("."),
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            popupChars = periodPopupChars
        )
        val enterKey = KeySpec(
            label = "↵",
            action = KeyAction.Enter,
            weight = if (isSplit) 1.75f else 1.4f,
            isFunctional = true,
            isAccent = true,
            icon = enterIconForImeAction(imeAction)
        )

        if (isSplit) {
            return listOf(
                listOf(
                    s("1"), s("2"), s("3"), s("4"), s("5"),
                    gap(1.8f),
                    s("6"), s("7"), s("8"), s("9"), s("0")
                ),
                listOf(
                    s("@"), s("#"), s("$"), s("_"), s("&"),
                    gap(1.8f),
                    s("-"), s("+"), s("("), s(")"), s("/")
                ),
                listOf(
                    page2Key, s("*"), s("\""), s("'"), s(":"),
                    gap(2.1f),
                    s(";"), s("!"), s("?"), backspaceKey
                ),
                listOf(
                    abcKey,
                    hideKey,
                    commaKey,
                    KeySpec(
                        label = "Space",
                        action = KeyAction.CommitText(" "),
                        weight = 2.1f,
                        longPressAction = KeyAction.OpenTrackpad,
                        isSpacebar = true
                    ),
                    gap(1.6f),
                    KeySpec(
                        label = "Space",
                        action = KeyAction.CommitText(" "),
                        weight = 2.2f,
                        longPressAction = KeyAction.OpenTrackpad,
                        isSpacebar = true
                    ),
                    periodKey,
                    enterKey
                )
            )
        }

        return listOf(
            numberRow,
            listOf(s("@"), s("#"), s("$"), s("_"), s("&"), s("-"), s("+"), s("("), s(")"), s("/")),
            listOf(
                page2Key,
                s("*"), s("\""), s("'"), s(":"), s(";"), s("!"), s("?"),
                backspaceKey
            ),
            listOf(
                abcKey,
                hideKey,
                commaKey,
                KeySpec(
                    label = "Space",
                    action = KeyAction.CommitText(" "),
                    weight = 3.7f,
                    longPressAction = KeyAction.OpenTrackpad,
                    isSpacebar = true
                ),
                periodKey,
                enterKey
            )
        )
    }

    fun symbolsPage2Rows(
        ctrlActive: Boolean = false,
        shiftActive: Boolean = false,
        altActive: Boolean = false,
        uiMovedToTop: Boolean = false,
        imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED,
        isSplit: Boolean = false
    ): List<List<KeySpec>> {
        fun s(ch: String) = KeySpec(ch, KeyAction.CommitText(ch))
        val escKey = KeySpec(
            label = "Esc",
            action = KeyAction.SendKeyEvent(KeyEvent.KEYCODE_ESCAPE),
            weight = if (isSplit) 1.15f else 1.25f,
            isFunctional = true,
            isAccent = true
        )
        val tabKey = KeySpec(
            label = "Tab",
            action = KeyAction.SendKeyEvent(KeyEvent.KEYCODE_TAB),
            weight = if (isSplit) 1.15f else 1.25f,
            isFunctional = true,
            isAccent = true
        )
        val upKey = KeySpec(
            label = "↑",
            action = KeyAction.SendKeyEvent(KeyEvent.KEYCODE_DPAD_UP),
            weight = if (isSplit) 1.15f else 1.25f,
            isFunctional = true,
            isRepeatable = true,
            isAccent = true,
            icon = KeyIcon.ARROW_UP
        )
        val leftKey = KeySpec(
            label = "←",
            action = KeyAction.SendKeyEvent(KeyEvent.KEYCODE_DPAD_LEFT),
            weight = if (isSplit) 1.2f else 1.25f,
            isFunctional = true,
            isRepeatable = true,
            isAccent = true,
            icon = KeyIcon.ARROW_LEFT
        )
        val downKey = KeySpec(
            label = "↓",
            action = KeyAction.SendKeyEvent(KeyEvent.KEYCODE_DPAD_DOWN),
            weight = if (isSplit) 1.2f else 1.25f,
            isFunctional = true,
            isRepeatable = true,
            isAccent = true,
            icon = KeyIcon.ARROW_DOWN
        )
        val rightKey = KeySpec(
            label = "→",
            action = KeyAction.SendKeyEvent(KeyEvent.KEYCODE_DPAD_RIGHT),
            weight = if (isSplit) 1.2f else 1.25f,
            isFunctional = true,
            isRepeatable = true,
            isAccent = true,
            icon = KeyIcon.ARROW_RIGHT
        )
        val page1Key = KeySpec(
            label = "2/2",
            action = KeyAction.SwitchMode(KeyboardMode.SYMBOLS_1),
            weight = if (isSplit) 1.25f else 1.4f,
            isFunctional = true
        )
        val ctrlKey = KeySpec(
            label = "Ctrl",
            action = KeyAction.ToggleCtrl,
            weight = if (isSplit) 1.05f else 1.05f,
            isFunctional = true,
            isAccent = true,
            isActiveModifier = ctrlActive
        )
        val shiftModKey = KeySpec(
            label = "⇧",
            action = KeyAction.ToggleShiftModifier,
            weight = if (isSplit) 1.0f else 1.05f,
            isFunctional = true,
            isAccent = true,
            isActiveModifier = shiftActive,
            icon = KeyIcon.SHIFT_MODIFIER
        )
        val optKey = KeySpec(
            label = "Opt",
            action = KeyAction.ToggleAlt,
            weight = if (isSplit) 1.05f else 1.05f,
            isFunctional = true,
            isAccent = true,
            isActiveModifier = altActive
        )
        val moveUiKey = KeySpec(
            label = "⤒",
            action = KeyAction.ToggleMoveUiToTop,
            weight = 1.0f,
            isFunctional = true,
            isAccent = true,
            isActiveModifier = uiMovedToTop,
            icon = KeyIcon.MOVE_UI_TOP
        )
        val imePickerKey = KeySpec(
            label = "⌨",
            action = KeyAction.ChooseInputMethod,
            weight = 1.1f,
            isFunctional = true,
            isAccent = true,
            icon = KeyIcon.IME_PICKER
        )
        val backspaceKey = KeySpec(
            label = "⌫",
            action = KeyAction.Backspace,
            weight = if (isSplit) 1.4f else 1.4f,
            isFunctional = true,
            isRepeatable = true,
            icon = KeyIcon.BACKSPACE
        )
        val abcKey = KeySpec(
            label = "ABC",
            action = KeyAction.SwitchMode(KeyboardMode.LETTERS),
            weight = if (isSplit) 1.3f else 1.4f,
            isFunctional = true
        )
        val hideKey = KeySpec(
            label = "⌄",
            action = KeyAction.HideKeyboard,
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            icon = KeyIcon.HIDE_KEYBOARD
        )
        val commaKey = KeySpec(
            label = ",",
            action = KeyAction.CommitText(","),
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            longPressAction = KeyAction.OpenEmoji
        )
        val periodKey = KeySpec(
            label = ".",
            action = KeyAction.CommitText("."),
            weight = if (isSplit) 0.95f else 1.0f,
            isFunctional = true,
            popupChars = periodPopupChars
        )
        val enterKey = KeySpec(
            label = "↵",
            action = KeyAction.Enter,
            weight = if (isSplit) 1.75f else 1.4f,
            isFunctional = true,
            isAccent = true,
            icon = enterIconForImeAction(imeAction)
        )

        if (isSplit) {
            return listOf(
                listOf(
                    escKey, tabKey, s("~"), s("`"), s("|"),
                    gap(1.4f),
                    s("\\"), s("{"), s("}"), upKey, s("^")
                ),
                listOf(
                    s("%"), s("="), s("<"), s(">"), s("["),
                    gap(1.6f),
                    s("]"), leftKey, downKey, rightKey
                ),
                listOf(
                    page1Key, ctrlKey, shiftModKey, optKey, s("×"),
                    gap(1.6f),
                    s("÷"), moveUiKey, imePickerKey, backspaceKey
                ),
                listOf(
                    abcKey,
                    hideKey,
                    commaKey,
                    KeySpec(
                        label = "Space",
                        action = KeyAction.CommitText(" "),
                        weight = 2.1f,
                        longPressAction = KeyAction.OpenTrackpad,
                        isSpacebar = true
                    ),
                    gap(1.6f),
                    KeySpec(
                        label = "Space",
                        action = KeyAction.CommitText(" "),
                        weight = 2.2f,
                        longPressAction = KeyAction.OpenTrackpad,
                        isSpacebar = true
                    ),
                    periodKey,
                    enterKey
                )
            )
        }

        return listOf(
            listOf(
                escKey, tabKey, s("~"), s("`"), s("|"), s("\\"), s("{"), s("}"), upKey, s("^")
            ),
            listOf(
                s("%"), s("="), s("<"), s(">"), s("["), s("]"), leftKey, downKey, rightKey
            ),
            listOf(
                page1Key, ctrlKey, shiftModKey, optKey, s("×"), s("÷"),
                moveUiKey, imePickerKey, backspaceKey
            ),
            listOf(
                abcKey,
                hideKey,
                commaKey,
                KeySpec(
                    label = "Space",
                    action = KeyAction.CommitText(" "),
                    weight = 3.7f,
                    longPressAction = KeyAction.OpenTrackpad,
                    isSpacebar = true
                ),
                periodKey,
                enterKey
            )
        )
    }
}
