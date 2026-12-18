package com.ark.keyss

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val Shape7dp = RoundedCornerShape(7.dp)
private val Shape8dp = RoundedCornerShape(8.dp)
private val Shape9dp = RoundedCornerShape(9.dp)
private val Shape10dp = RoundedCornerShape(10.dp)
private val Shape12dp = RoundedCornerShape(12.dp)

internal data class PunctuationPopupState(
    val chars: List<String>,
    val selectedIndex: Int,
    val keyRect: Rect
)

@Composable
internal fun TopUtilityAndSuggestionBar(
    mode: KeyboardMode,
    suggestions: List<String>,
    showSuggestions: Boolean,
    showUtilityBar: Boolean,
    quickPasteText: String?,
    ctrlActive: Boolean,
    altActive: Boolean,
    height: Dp,
    colors: SamsungKeyboardColors,
    onSelectSuggestion: (String) -> Unit,
    onQuickPaste: (String) -> Unit,
    onDismissQuickPaste: () -> Unit,
    onClearCtrl: () -> Unit,
    onClearAlt: () -> Unit,
    onEditCommand: (EditCommandType) -> Unit,
    onToggleClipboard: () -> Unit,
    onToggleEmoji: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val hasArmedModifiers = ctrlActive || altActive
    val showWordSlots = showSuggestions &&
        suggestions.isNotEmpty() &&
        mode != KeyboardMode.EMOJI &&
        mode != KeyboardMode.CLIPBOARD

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(colors.keyboardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Always show armed CTRL / OPT status badges when active so shortcuts across ABC are unmistakable
            if (hasArmedModifiers) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    if (ctrlActive) {
                        ArmedModifierPill(
                            label = "CTRL",
                            colors = colors,
                            onDismiss = onClearCtrl
                        )
                    }
                    if (altActive) {
                        ArmedModifierPill(
                            label = "OPT",
                            colors = colors,
                            onDismiss = onClearAlt
                        )
                    }
                }
            }

            if (showWordSlots) {
                val leftWord = suggestions.getOrNull(1)
                val centerWord = suggestions.getOrNull(0)
                val rightWord = suggestions.getOrNull(2)

                SuggestionSlotView(
                    word = leftWord,
                    isPrimary = false,
                    colors = colors,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onSelect = onSelectSuggestion
                )
                VerticalBarDivider(colors)
                SuggestionSlotView(
                    word = centerWord,
                    isPrimary = true,
                    colors = colors,
                    modifier = Modifier
                        .weight(1.18f)
                        .fillMaxHeight(),
                    onSelect = onSelectSuggestion
                )
                VerticalBarDivider(colors)
                SuggestionSlotView(
                    word = rightWord,
                    isPrimary = false,
                    colors = colors,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onSelect = onSelectSuggestion
                )
            } else if (showUtilityBar) {
                if (quickPasteText != null && mode != KeyboardMode.CLIPBOARD) {
                    // 1-tap fresh clipboard quick-paste pill
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp)
                            .clip(Shape10dp)
                            .background(colors.accentKeyBackground.copy(alpha = 0.22f))
                            .border(
                                width = 1.dp,
                                color = colors.accentKeyBackground.copy(alpha = 0.7f),
                                shape = Shape10dp
                            )
                            .clickable { onQuickPaste(quickPasteText) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paste:",
                            color = colors.accentKeyBackground,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = quickPasteText.replace('\n', ' '),
                            color = colors.keyText,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable { onDismissQuickPaste() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "×",
                                color = colors.functionalKeyText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    UtilityIconButton(
                        active = mode == KeyboardMode.CLIPBOARD,
                        colors = colors,
                        onClick = onToggleClipboard
                    ) { color -> ClipboardIconCanvas(color) }
                    UtilityIconButton(
                        active = mode == KeyboardMode.EMOJI,
                        colors = colors,
                        onClick = onToggleEmoji
                    ) { color -> EmojiIconCanvas(color) }
                } else {
                    // Idle smart utility toolbar: Clipboard | Emoji | Copy | Paste | Undo | All | Settings
                    UtilityIconButton(
                        active = mode == KeyboardMode.CLIPBOARD,
                        colors = colors,
                        onClick = onToggleClipboard
                    ) { color -> ClipboardIconCanvas(color) }

                    UtilityIconButton(
                        active = mode == KeyboardMode.EMOJI,
                        colors = colors,
                        onClick = onToggleEmoji
                    ) { color -> EmojiIconCanvas(color) }

                    VerticalBarDivider(colors)

                    UtilityTextChip(
                        label = "Copy",
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        onClick = { onEditCommand(EditCommandType.COPY) }
                    )
                    UtilityTextChip(
                        label = "Paste",
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        onClick = { onEditCommand(EditCommandType.PASTE) }
                    )
                    UtilityTextChip(
                        label = "Undo",
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        onClick = { onEditCommand(EditCommandType.UNDO) }
                    )
                    UtilityTextChip(
                        label = "All",
                        colors = colors,
                        modifier = Modifier.weight(0.85f),
                        onClick = { onEditCommand(EditCommandType.SELECT_ALL) }
                    )

                    VerticalBarDivider(colors)

                    UtilityIconButton(
                        active = false,
                        colors = colors,
                        onClick = onOpenSettings
                    ) { color -> MiniGearIconCanvas(color) }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(colors.functionalKeyPressed.copy(alpha = 0.45f))
        )
    }
}

@Composable
private fun ArmedModifierPill(
    label: String,
    colors: SamsungKeyboardColors,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(Shape7dp)
            .background(colors.activeModifierBackground)
            .border(1.dp, Color.White.copy(alpha = 0.6f), Shape7dp)
            .clickable { onDismiss() }
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$label ×",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun VerticalBarDivider(colors: SamsungKeyboardColors) {
    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .width(1.dp)
            .height(17.dp)
            .background(colors.functionalKeyPressed.copy(alpha = 0.65f))
    )
}

@Composable
private fun UtilityTextChip(
    label: String,
    colors: SamsungKeyboardColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 2.dp, vertical = 5.dp)
            .clip(Shape7dp)
            .background(if (isPressed) colors.functionalKeyPressed else Color.Transparent)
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
            color = colors.functionalKeyText,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun UtilityIconButton(
    active: Boolean,
    colors: SamsungKeyboardColors,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }
    val bg = when {
        active -> colors.accentKeyBackground
        isPressed -> colors.functionalKeyPressed
        else -> Color.Transparent
    }
    val tint = if (active) Color.White else colors.functionalKeyText
    Box(
        modifier = Modifier
            .size(34.dp)
            .padding(3.dp)
            .clip(Shape8dp)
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
        icon(tint)
    }
}

@Composable
private fun SuggestionSlotView(
    word: String?,
    isPrimary: Boolean,
    colors: SamsungKeyboardColors,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    val currentWord by rememberUpdatedState(word)
    val currentOnSelect by rememberUpdatedState(onSelect)
    var isPressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .padding(horizontal = 3.dp, vertical = 4.dp)
            .clip(Shape8dp)
            .background(
                if (isPressed && word != null) colors.functionalKeyPressed else Color.Transparent
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val tappedWord = currentWord ?: return@awaitEachGesture
                    down.consume()
                    isPressed = true
                    val up = try {
                        waitForUpOrCancellation()
                    } finally {
                        isPressed = false
                    }
                    if (up != null) {
                        up.consume()
                        currentOnSelect(tappedWord)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (word != null) {
            Text(
                text = word,
                color = if (isPrimary) colors.keyText else colors.functionalKeyText,
                fontSize = if (isPrimary) 15.5.sp else 14.5.sp,
                fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
internal fun PunctuationPopupOverlay(
    state: PunctuationPopupState,
    gridTopOffsetPx: Float,
    containerWidthPx: Float,
    colors: SamsungKeyboardColors
) {
    val density = LocalDensity.current
    val itemWidthPx = with(density) { 36.dp.toPx() }
    val stripPadPx = with(density) { 8.dp.toPx() }
    val stripWidthPx = (state.chars.size * itemWidthPx + stripPadPx * 2f)
        .coerceAtMost(containerWidthPx - with(density) { 12.dp.toPx() })
    val stripHeightPx = with(density) { 48.dp.toPx() }
    val edgeMarginPx = with(density) { 6.dp.toPx() }
    val gapAboveKeyPx = with(density) { 6.dp.toPx() }

    val leftPx = (state.keyRect.center.x - stripWidthPx / 2f)
        .coerceIn(edgeMarginPx, (containerWidthPx - stripWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx))
    val topPx = (gridTopOffsetPx + state.keyRect.top - stripHeightPx - gapAboveKeyPx)
        .coerceAtLeast(edgeMarginPx)

    val stripWidthDp = with(density) { stripWidthPx.toDp() }
    val stripHeightDp = with(density) { stripHeightPx.toDp() }

    Row(
        modifier = Modifier
            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
            .width(stripWidthDp)
            .height(stripHeightDp)
            .shadow(elevation = 10.dp, shape = Shape12dp, clip = false)
            .clip(Shape12dp)
            .background(colors.popupBackground)
            .border(1.dp, colors.popupBorder, Shape12dp)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        state.chars.forEachIndexed { idx, ch ->
            val selected = (idx == state.selectedIndex)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(Shape8dp)
                    .background(if (selected) colors.accentKeyBackground else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch,
                    color = if (selected) Color.White else colors.popupText,
                    fontSize = 20.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

internal fun computePunctuationSelectedIndex(
    fingerX: Float,
    keyRect: Rect,
    charsCount: Int,
    containerWidthPx: Float,
    densityPx: Float
): Int {
    if (charsCount <= 1) return 0
    val itemWidthPx = 36f * densityPx
    val stripPadPx = 8f * densityPx
    val edgeMarginPx = 6f * densityPx
    val stripWidthPx = (charsCount * itemWidthPx + stripPadPx * 2f)
        .coerceAtMost(containerWidthPx - 12f * densityPx)
    val leftPx = (keyRect.center.x - stripWidthPx / 2f)
        .coerceIn(edgeMarginPx, (containerWidthPx - stripWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx))
    val innerLeft = leftPx + 4f * densityPx
    val innerWidth = (stripWidthPx - 8f * densityPx).coerceAtLeast(1f)
    val ratio = ((fingerX - innerLeft) / innerWidth).coerceIn(0f, 0.9999f)
    return (ratio * charsCount).toInt().coerceIn(0, charsCount - 1)
}

@Composable
internal fun SwipeDeleteBadgeOverlay(
    deletedWordCount: Int,
    anchorRect: Rect,
    gridTopOffsetPx: Float,
    containerWidthPx: Float,
    colors: SamsungKeyboardColors
) {
    val density = LocalDensity.current
    val badgeWidthPx = with(density) { 104.dp.toPx() }
    val badgeHeightPx = with(density) { 34.dp.toPx() }
    val marginPx = with(density) { 8.dp.toPx() }
    val leftPx = (anchorRect.center.x - badgeWidthPx / 2f)
        .coerceIn(marginPx, (containerWidthPx - badgeWidthPx - marginPx).coerceAtLeast(marginPx))
    val topPx = (gridTopOffsetPx + anchorRect.top - badgeHeightPx - with(density) { 6.dp.toPx() })
        .coerceAtLeast(marginPx)
    val text = if (deletedWordCount == 1) "⌫ 1 word" else "⌫ $deletedWordCount words"

    Box(
        modifier = Modifier
            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
            .width(104.dp)
            .height(34.dp)
            .shadow(elevation = 6.dp, shape = Shape10dp, clip = false)
            .clip(Shape10dp)
            .background(colors.accentKeyBackground)
            .border(1.dp, Color.White.copy(alpha = 0.4f), Shape10dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private data class EmojiCategory(
    val icon: String,
    val label: String,
    val emojis: List<String>
)

private val defaultEmojiCategories: List<EmojiCategory> = listOf(
    EmojiCategory(
        icon = "😀",
        label = "Smileys",
        emojis = listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉",
            "😊", "😇", "🥰", "😍", "🤩", "😘", "😋", "😛", "😜", "🤪",
            "🤨", "🧐", "🤓", "😎", "🥳", "😏", "😒", "😞", "😔", "😟",
            "😕", "🙁", "😣", "😖", "😫", "😩", "🥺", "😢", "😭", "😤",
            "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰",
            "🤗", "🤔", "🤭", "🤫", "🤥", "😶", "😐", "😑", "😬", "🙄",
            "😯", "😦", "😮", "😲", "🥱", "😴", "🤤", "😪", "😵", "🤐",
            "🤢", "🤮", "🤧", "😷", "🤒", "🤕", "🤑", "🤠", "😈", "👻"
        )
    ),
    EmojiCategory(
        icon = "👍",
        label = "Gestures",
        emojis = listOf(
            "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🤟", "🤘", "🤙",
            "👈", "👉", "👆", "👇", "☝️", "✋", "🤚", "🖐️", "🖖", "👋",
            "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💪", "🦾",
            "👀", "🧠", "🫡", "🤦", "🤷", "🙋", "🙆", "🙅", "💁", "🧑‍💻"
        )
    ),
    EmojiCategory(
        icon = "❤️",
        label = "Hearts",
        emojis = listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔",
            "❤️‍🔥", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟", "✨",
            "⭐", "🌟", "💫", "🔥", "💥", "💯", "✅", "❌", "⚠️", "🚀",
            "🎉", "🎊", "🏆", "🥇", "🎯", "💡", "🔔", "📌", "📍", "🏷️"
        )
    ),
    EmojiCategory(
        icon = "💻",
        label = "Tech",
        emojis = listOf(
            "💻", "🖥️", "⌨️", "🖱️", "📱", "📲", "⚙️", "🛠️", "🔧", "🔨",
            "🔩", "🧪", "🧬", "📊", "📈", "📉", "📋", "📁", "📂", "📄",
            "📝", "🔒", "🔓", "🔑", "🔐", "🛡️", "🌐", "📡", "🔋", "🔌",
            "💾", "💿", "🗄️", "🗑️", "📦", "📤", "📥", "📧", "💬", "🔍"
        )
    ),
    EmojiCategory(
        icon = "☕",
        label = "Food",
        emojis = listOf(
            "☕", "🍵", "🧋", "🍺", "🍷", "🥂", "🍕", "🍔", "🍟", "🌭",
            "🥪", "🌮", "🍜", "🍣", "🍱", "🍛", "🍚", "🍰", "🎂", "🍩",
            "🍪", "🍫", "🍎", "🍌", "🍓", "🍇", "🥑", "🌶️", "🌞", "🌙",
            "⛅", "🌧️", "⚡", "🌈", "🌸", "🌿", "🌴", "🐱", "🐶", "🦊"
        )
    )
)

@Composable
internal fun EmojiPanelView(
    totalHeight: Dp,
    isWide: Boolean,
    recentEmojis: List<String>,
    colors: SamsungKeyboardColors,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackToAbc: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentOnBackspace by rememberUpdatedState(onBackspace)
    var selectedTab by remember { mutableIntStateOf(if (recentEmojis.isNotEmpty()) 0 else 1) }

    val tabs = remember(recentEmojis) {
        buildList {
            add(EmojiCategory(icon = "🕒", label = "Recent", emojis = recentEmojis))
            addAll(defaultEmojiCategories)
        }
    }
    val activeEmojis = tabs.getOrNull(selectedTab)?.emojis.orEmpty()
    val columns = if (isWide) 10 else 8

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .background(colors.keyboardBackground)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        if (activeEmojis.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Recently used emojis will appear here",
                    color = colors.spaceLabelText,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(activeEmojis, key = { it }) { emoji ->
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(Shape8dp)
                            .clickable { onEmojiSelected(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 23.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Bottom bar: ABC | Category Tabs | Repeatable Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(colors.functionalKeyBackground)
                    .clickable { onBackToAbc() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ABC",
                    color = colors.functionalKeyText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, cat ->
                    val isSelected = (idx == selectedTab)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 1.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                if (isSelected) colors.accentKeyBackground.copy(alpha = 0.25f) else Color.Transparent
                            )
                            .clickable { selectedTab = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.icon,
                            fontSize = 17.sp
                        )
                    }
                }
            }

            // Repeatable Backspace
            var bsPressed by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (bsPressed) colors.functionalKeyPressed else colors.functionalKeyBackground)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            bsPressed = true
                            currentOnBackspace()
                            val repeatJob: Job = scope.launch {
                                delay(360L)
                                while (isActive) {
                                    currentOnBackspace()
                                    delay(55L)
                                }
                            }
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                repeatJob.cancel()
                                bsPressed = false
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⌫",
                    color = colors.functionalKeyText,
                    fontSize = 17.sp
                )
            }
        }
    }
}

@Composable
internal fun ClipboardPanelView(
    totalHeight: Dp,
    isWide: Boolean,
    entries: List<ClipboardEntry>,
    colors: SamsungKeyboardColors,
    onPasteEntry: (String) -> Unit,
    onTogglePin: (Long) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onClearUnpinned: () -> Unit,
    onBackToAbc: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .background(colors.keyboardBackground)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(colors.functionalKeyBackground)
                    .clickable { onBackToAbc() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "← ABC",
                    color = colors.functionalKeyText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "Clipboard",
                color = colors.keyText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            if (entries.any { !it.isPinned }) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(colors.functionalKeyBackground)
                        .clickable { onClearUnpinned() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Clear recent",
                        color = colors.functionalKeyText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Copied text & pinned snippets will appear here",
                    color = colors.spaceLabelText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val cols = if (isWide) 2 else 1
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    ClipboardItemCard(
                        entry = entry,
                        colors = colors,
                        onPaste = { onPasteEntry(entry.text) },
                        onTogglePin = { onTogglePin(entry.id) },
                        onDelete = { onDeleteEntry(entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClipboardItemCard(
    entry: ClipboardEntry,
    colors: SamsungKeyboardColors,
    onPaste: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shape9dp)
            .background(colors.standardKeyBackground)
            .then(
                if (entry.isPinned) {
                    Modifier.border(1.dp, colors.accentKeyBackground.copy(alpha = 0.75f), Shape9dp)
                } else {
                    Modifier
                }
            )
            .clickable { onPaste() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = entry.text.replace('\n', ' '),
            color = colors.keyText,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (entry.isPinned) colors.accentKeyBackground else colors.functionalKeyBackground
                )
                .clickable { onTogglePin() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "📌",
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(colors.functionalKeyBackground)
                .clickable { onDelete() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "×",
                color = colors.functionalKeyText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ClipboardIconCanvas(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.20f),
            size = Size(w * 0.64f, h * 0.70f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = stroke)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.34f, h * 0.10f),
            size = Size(w * 0.32f, h * 0.18f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            style = Fill
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.48f),
            end = Offset(w * 0.68f, h * 0.48f),
            strokeWidth = stroke * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.68f),
            end = Offset(w * 0.58f, h * 0.68f),
            strokeWidth = stroke * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun EmojiIconCanvas(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        drawCircle(
            color = color,
            radius = w * 0.42f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = stroke)
        )
        val eyeR = 1.05.dp.toPx()
        drawCircle(color = color, radius = eyeR, center = Offset(w * 0.36f, h * 0.42f))
        drawCircle(color = color, radius = eyeR, center = Offset(w * 0.64f, h * 0.42f))
        drawArc(
            color = color,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.34f),
            size = Size(w * 0.44f, h * 0.40f),
            style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun MiniGearIconCanvas(color: Color) {
    Canvas(modifier = Modifier.size(15.dp)) {
        val w = size.width
        val cx = w / 2f
        val cy = size.height / 2f
        val ringStroke = 1.4.dp.toPx()
        val toothStroke = 1.5.dp.toPx()
        val ringRadius = w * 0.23f
        val toothInner = w * 0.29f
        val toothOuter = w * 0.45f
        for (i in 0 until 8) {
            val rad = Math.toRadians(i * 45.0)
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()
            drawLine(
                color = color,
                start = Offset(cx + c * toothInner, cy + s * toothInner),
                end = Offset(cx + c * toothOuter, cy + s * toothOuter),
                strokeWidth = toothStroke,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = color,
            radius = ringRadius,
            center = Offset(cx, cy),
            style = Stroke(width = ringStroke)
        )
    }
}
