/*
 * Copyright 2026 Evgeny Sidorov (decfile.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.decfile.uise.editor

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.R as UiseR

/**
 * A button of [UiseRichTextToolbar], in the order of the bar. [group] is its group between separators (desktop
 * `messageeditortoolbar.cpp:484-733`). The desktop's Table and Check spelling are left out: tables are kept as
 * their source, and the keyboard checks spelling.
 */
enum class UiseRichTextToolbarButton(internal val group: Int) {
    Undo(0),
    Redo(0),
    Bold(1),
    Italic(1),
    Underline(1),
    Strikethrough(1),
    InlineCode(1),
    Heading(2),
    BulletList(2),
    NumberedList(2),
    IndentIncrease(2),
    IndentDecrease(2),
    Blockquote(2),
    CodeBlock(2),
    HorizontalRule(2),
    Link(3),
    RemoveLink(3),
    Mention(3),
    ClearFormatting(3),
}

/**
 * The order in which buttons leave the bar for the ⋯ menu, first the cheapest to lose (desktop
 * `messageeditortoolbar.cpp:185-207`). Close and the mode never leave.
 */
internal val UiseToolbarDemotionOrder =
    listOf(
        UiseRichTextToolbarButton.Mention,
        UiseRichTextToolbarButton.ClearFormatting,
        UiseRichTextToolbarButton.HorizontalRule,
        UiseRichTextToolbarButton.CodeBlock,
        UiseRichTextToolbarButton.Blockquote,
        UiseRichTextToolbarButton.IndentDecrease,
        UiseRichTextToolbarButton.IndentIncrease,
        UiseRichTextToolbarButton.RemoveLink,
        UiseRichTextToolbarButton.Link,
        UiseRichTextToolbarButton.NumberedList,
        UiseRichTextToolbarButton.BulletList,
        UiseRichTextToolbarButton.Heading,
        UiseRichTextToolbarButton.InlineCode,
        UiseRichTextToolbarButton.Strikethrough,
        UiseRichTextToolbarButton.Underline,
        UiseRichTextToolbarButton.Redo,
        UiseRichTextToolbarButton.Undo,
        UiseRichTextToolbarButton.Italic,
        UiseRichTextToolbarButton.Bold,
    )

/** The buttons on the bar and those in the ⋯ menu, both in the order of the bar. */
internal data class UiseToolbarLayout(
    val bar: List<UiseRichTextToolbarButton>,
    val overflow: List<UiseRichTextToolbarButton>,
)

internal val ToolbarButtonSize = 48.dp
internal val ToolbarSeparatorWidth = 9.dp

/**
 * Which of [visible] fit on a bar [width] wide next to [fixed] buttons that never leave it (close and the mode).
 * Buttons leave in [UiseToolbarDemotionOrder] until the rest fits with the ⋯ button; a separator stands before
 * each group that keeps a button (desktop `messageeditortoolbar.cpp:1079-1201`).
 */
internal fun uiseToolbarLayout(
    width: Dp,
    visible: List<UiseRichTextToolbarButton>,
    fixed: Int,
): UiseToolbarLayout {
    val bar = visible.toMutableList()
    val overflow = ArrayList<UiseRichTextToolbarButton>()
    fun needed(): Dp {
        val groups = bar.map { it.group }.distinct().size
        val separators = if (fixed > 0) groups else (groups - 1).coerceAtLeast(0)
        val buttons = fixed + bar.size + if (overflow.isEmpty()) 0 else 1
        return ToolbarButtonSize * buttons + ToolbarSeparatorWidth * separators
    }
    for (button in UiseToolbarDemotionOrder) {
        if (needed() <= width) break
        if (bar.remove(button)) overflow.add(button)
    }
    return UiseToolbarLayout(bar, overflow.sortedBy { it.ordinal })
}

@get:StringRes
internal val UiseRichTextToolbarButton.label: Int
    get() =
        when (this) {
            UiseRichTextToolbarButton.Undo -> R.string.uise_editor_undo
            UiseRichTextToolbarButton.Redo -> R.string.uise_editor_redo
            UiseRichTextToolbarButton.Bold -> R.string.uise_editor_bold
            UiseRichTextToolbarButton.Italic -> R.string.uise_editor_italic
            UiseRichTextToolbarButton.Underline -> R.string.uise_editor_underline
            UiseRichTextToolbarButton.Strikethrough -> R.string.uise_editor_strikethrough
            UiseRichTextToolbarButton.InlineCode -> R.string.uise_editor_inline_code
            UiseRichTextToolbarButton.Heading -> R.string.uise_editor_heading
            UiseRichTextToolbarButton.BulletList -> R.string.uise_editor_bullet_list
            UiseRichTextToolbarButton.NumberedList -> R.string.uise_editor_numbered_list
            UiseRichTextToolbarButton.IndentIncrease -> R.string.uise_editor_indent_increase
            UiseRichTextToolbarButton.IndentDecrease -> R.string.uise_editor_indent_decrease
            UiseRichTextToolbarButton.Blockquote -> R.string.uise_editor_quote
            UiseRichTextToolbarButton.CodeBlock -> R.string.uise_editor_code_block
            UiseRichTextToolbarButton.HorizontalRule -> R.string.uise_editor_divider
            UiseRichTextToolbarButton.Link -> R.string.uise_editor_link
            UiseRichTextToolbarButton.RemoveLink -> R.string.uise_editor_remove_link
            UiseRichTextToolbarButton.Mention -> R.string.uise_editor_mention
            UiseRichTextToolbarButton.ClearFormatting -> R.string.uise_editor_clear_formatting
        }

@DrawableRes
private fun UiseRichTextToolbarButton.icon(heading: Int): Int =
    when (this) {
        UiseRichTextToolbarButton.Undo -> UiseR.drawable.uise_ic_arrow_back_up
        UiseRichTextToolbarButton.Redo -> UiseR.drawable.uise_ic_arrow_forward_up
        UiseRichTextToolbarButton.Bold -> UiseR.drawable.uise_ic_bold
        UiseRichTextToolbarButton.Italic -> UiseR.drawable.uise_ic_italic
        UiseRichTextToolbarButton.Underline -> UiseR.drawable.uise_ic_underline
        UiseRichTextToolbarButton.Strikethrough -> UiseR.drawable.uise_ic_strikethrough
        UiseRichTextToolbarButton.InlineCode -> UiseR.drawable.uise_ic_code
        UiseRichTextToolbarButton.Heading -> headingIcon(heading)
        UiseRichTextToolbarButton.BulletList -> UiseR.drawable.uise_ic_list
        UiseRichTextToolbarButton.NumberedList -> UiseR.drawable.uise_ic_list_numbers
        UiseRichTextToolbarButton.IndentIncrease -> UiseR.drawable.uise_ic_indent_increase
        UiseRichTextToolbarButton.IndentDecrease -> UiseR.drawable.uise_ic_indent_decrease
        UiseRichTextToolbarButton.Blockquote -> UiseR.drawable.uise_ic_blockquote
        UiseRichTextToolbarButton.CodeBlock -> UiseR.drawable.uise_ic_source_code
        UiseRichTextToolbarButton.HorizontalRule -> UiseR.drawable.uise_ic_separator_horizontal
        UiseRichTextToolbarButton.Link -> UiseR.drawable.uise_ic_link
        UiseRichTextToolbarButton.RemoveLink -> UiseR.drawable.uise_ic_unlink
        UiseRichTextToolbarButton.Mention -> UiseR.drawable.uise_ic_at
        UiseRichTextToolbarButton.ClearFormatting -> UiseR.drawable.uise_ic_clear_formatting
    }

/** The icon of a heading level, so that the button shows the current one (desktop `messageeditortoolbar.cpp:74-84`). */
@DrawableRes
private fun headingIcon(level: Int): Int =
    when (level) {
        1 -> UiseR.drawable.uise_ic_h_1
        2 -> UiseR.drawable.uise_ic_h_2
        3 -> UiseR.drawable.uise_ic_h_3
        else -> UiseR.drawable.uise_ic_heading
    }

@DrawableRes
private fun modeIcon(mode: UiseEditingMode): Int =
    when (mode) {
        UiseEditingMode.Formatted -> UiseR.drawable.uise_ic_typography
        UiseEditingMode.Markdown -> UiseR.drawable.uise_ic_markdown
        UiseEditingMode.Plain -> UiseR.drawable.uise_ic_letter_case
    }

@StringRes
private fun modeLabel(mode: UiseEditingMode): Int =
    when (mode) {
        UiseEditingMode.Formatted -> R.string.uise_editor_mode_formatted
        UiseEditingMode.Markdown -> R.string.uise_editor_mode_markdown
        UiseEditingMode.Plain -> R.string.uise_editor_mode_plain
    }

/**
 * The formatting toolbar of an editor, one row 48 dp high. It starts with Close (when [onClose] is given) and the
 * mode menu, then undo and redo, the styles, the lines and blocks, and links. Buttons that do not fit go into a ⋯
 * menu, a grid of icons, in the desktop's order. The name of a button shows on a long press.
 *
 * The buttons do not take the focus, so the keyboard stays open. Bold, italic, underline, strikethrough, code, the
 * lists and the quote show whether the selection has them.
 *
 * @param onLinkRequest called by Link with what a link dialog starts with, [UiseLinkDialog] for example.
 * @param onMentionRequest called by Mention, to open a list of people; without it, there is no Mention button.
 */
@Composable
fun UiseRichTextToolbar(
    state: UiseRichTextEditorState,
    onLinkRequest: (UiseLinkRequest) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    onMentionRequest: (() -> Unit)? = null,
) {
    val format = state.formatState
    val formatted = state.mode == UiseEditingMode.Formatted
    val codePlaceholder = stringResource(R.string.uise_editor_code_placeholder)
    val visible =
        UiseRichTextToolbarButton.entries.filter { button ->
            when (button) {
                // Desktop: shown only while the caret is in a link (MessageEditor::syncToolbarState).
                UiseRichTextToolbarButton.RemoveLink -> formatted && format.insideLink
                UiseRichTextToolbarButton.Mention -> onMentionRequest != null
                else -> true
            }
        }
    val actions =
        ToolbarActions(
            state = state,
            format = format,
            codePlaceholder = codePlaceholder,
            onLinkRequest = onLinkRequest,
            onMentionRequest = onMentionRequest,
        )
    BoxWithConstraints(modifier.fillMaxWidth().height(ToolbarButtonSize)) {
        val fixed = (if (onClose != null) 1 else 0) + 1
        val layout = uiseToolbarLayout(maxWidth, visible, fixed)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onClose != null) {
                ToolbarIconButton(stringResource(R.string.uise_editor_close), UiseR.drawable.uise_ic_x, enabled = true, onClick = onClose)
            }
            ModeButton(state)
            var group = -1
            for (button in layout.bar) {
                if (button.group != group) {
                    ToolbarSeparator()
                    group = button.group
                }
                ToolbarButton(button, actions)
            }
            Spacer(Modifier.weight(1f))
            if (layout.overflow.isNotEmpty()) OverflowButton(layout.overflow, actions)
        }
    }
}

/** What the buttons do and show, for the bar and for the ⋯ menu. */
private class ToolbarActions(
    val state: UiseRichTextEditorState,
    val format: UiseRichFormatState,
    val codePlaceholder: String,
    val onLinkRequest: (UiseLinkRequest) -> Unit,
    val onMentionRequest: (() -> Unit)?,
) {
    private val formatted = state.mode == UiseEditingMode.Formatted

    fun enabled(button: UiseRichTextToolbarButton): Boolean =
        when (button) {
            UiseRichTextToolbarButton.Undo -> state.canUndo
            UiseRichTextToolbarButton.Redo -> state.canRedo
            UiseRichTextToolbarButton.IndentIncrease -> formatted && format.canIndent
            UiseRichTextToolbarButton.IndentDecrease -> formatted && format.canOutdent
            // Desktop ME:6582-6589: Link stays in the Markdown mode, where it writes the source.
            UiseRichTextToolbarButton.Link -> state.mode != UiseEditingMode.Plain && state.linkRequest() != null
            UiseRichTextToolbarButton.Mention -> true
            else -> formatted
        }

    /** Whether a toggle button is on, or null for a button that is not a toggle. */
    fun checked(button: UiseRichTextToolbarButton): Boolean? =
        when (button) {
            UiseRichTextToolbarButton.Bold -> format.bold
            UiseRichTextToolbarButton.Italic -> format.italic
            UiseRichTextToolbarButton.Underline -> format.underline
            UiseRichTextToolbarButton.Strikethrough -> format.strikethrough
            UiseRichTextToolbarButton.InlineCode -> format.code
            UiseRichTextToolbarButton.BulletList -> format.bulletList
            UiseRichTextToolbarButton.NumberedList -> format.numberedList
            UiseRichTextToolbarButton.Blockquote -> format.quote > 0
            else -> null
        }

    fun click(button: UiseRichTextToolbarButton) {
        when (button) {
            UiseRichTextToolbarButton.Undo -> state.undo()
            UiseRichTextToolbarButton.Redo -> state.redo()
            UiseRichTextToolbarButton.Bold -> state.toggle(UiseRichStyle.Bold)
            UiseRichTextToolbarButton.Italic -> state.toggle(UiseRichStyle.Italic)
            UiseRichTextToolbarButton.Underline -> state.toggle(UiseRichStyle.Underline)
            UiseRichTextToolbarButton.Strikethrough -> state.toggle(UiseRichStyle.Strikethrough)
            UiseRichTextToolbarButton.InlineCode -> state.toggle(UiseRichStyle.Code)
            UiseRichTextToolbarButton.Heading -> Unit
            UiseRichTextToolbarButton.BulletList -> state.toggleList(numbered = false)
            UiseRichTextToolbarButton.NumberedList -> state.toggleList(numbered = true)
            UiseRichTextToolbarButton.IndentIncrease -> state.indent(1)
            UiseRichTextToolbarButton.IndentDecrease -> state.indent(-1)
            UiseRichTextToolbarButton.Blockquote -> state.toggleQuote()
            UiseRichTextToolbarButton.CodeBlock -> state.insertCodeBlock(codePlaceholder)
            UiseRichTextToolbarButton.HorizontalRule -> state.insertDivider()
            UiseRichTextToolbarButton.Link -> state.linkRequest()?.let(onLinkRequest)
            UiseRichTextToolbarButton.RemoveLink -> state.removeLink()
            UiseRichTextToolbarButton.Mention -> onMentionRequest?.invoke()
            UiseRichTextToolbarButton.ClearFormatting -> state.clearFormatting()
        }
    }
}

@Composable
private fun ToolbarButton(
    button: UiseRichTextToolbarButton,
    actions: ToolbarActions,
    afterClick: () -> Unit = {},
) {
    val label = stringResource(button.label)
    if (button == UiseRichTextToolbarButton.Heading) {
        HeadingButton(actions, afterClick)
        return
    }
    val checked = actions.checked(button)
    val enabled = actions.enabled(button)
    val icon = button.icon(actions.format.heading)
    if (checked == null) {
        ToolbarIconButton(label, icon, enabled) {
            actions.click(button)
            afterClick()
        }
    } else {
        ToolbarToggleButton(label, icon, enabled, checked) {
            actions.click(button)
            afterClick()
        }
    }
}

/** Shows [label] on a long press over [content]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WithTooltip(
    label: String,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
        focusable = false,
        content = content,
    )
}

@Composable
private fun ToolbarIconButton(
    label: String,
    @DrawableRes icon: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    WithTooltip(label) {
        IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(ToolbarButtonSize)) {
            UiseIcon(icon, contentDescription = label)
        }
    }
}

@Composable
private fun ToolbarToggleButton(
    label: String,
    @DrawableRes icon: Int,
    enabled: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val colors = UiseTheme.colors
    WithTooltip(label) {
        IconToggleButton(
            checked = checked,
            onCheckedChange = { onClick() },
            enabled = enabled,
            modifier = Modifier.size(ToolbarButtonSize),
            colors =
                IconButtonDefaults.iconToggleButtonColors(
                    checkedContainerColor = colors.primary.copy(alpha = 0.12f),
                    checkedContentColor = colors.primary,
                ),
        ) {
            UiseIcon(icon, contentDescription = label)
        }
    }
}

@Composable
private fun ToolbarSeparator() {
    Box(
        Modifier
            .padding(horizontal = (ToolbarSeparatorWidth - 1.dp) / 2)
            .width(1.dp)
            .height(24.dp)
            .background(UiseTheme.colors.outlineVariant),
    )
}

/** Popups that leave the focus in the text, so that the keyboard stays open. */
private val MenuProperties = PopupProperties(focusable = false)

/**
 * Whether a toolbar menu is open, toggled by its button.
 *
 * A popup that does not take the focus lets a touch outside it reach the window below. A tap on the button of an
 * open menu therefore first dismisses the menu (as the finger goes down) and then clicks the button (as it goes
 * up), which would open the menu again. The click is ignored when the menu was dismissed during that same tap.
 */
@Stable
internal class ToolbarMenuState {
    var open by mutableStateOf(false)
        private set

    private var downAt = Long.MIN_VALUE
    private var dismissedAt = Long.MIN_VALUE

    /** The time a touch went down on the button, on the [SystemClock.uptimeMillis] clock. */
    fun onButtonDown(uptime: Long) {
        downAt = uptime
    }

    fun onButtonClick() {
        open = !open && dismissedAt < downAt
    }

    fun onDismissRequest(uptime: Long = SystemClock.uptimeMillis()) {
        if (open) dismissedAt = uptime
        open = false
    }

    fun close() {
        open = false
    }
}

/** Tells [menu] when a touch goes down on the button, before the button sees it. */
private fun Modifier.menuButton(menu: ToolbarMenuState): Modifier =
    pointerInput(menu) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }?.let { menu.onButtonDown(it.uptimeMillis) }
            }
        }
    }

@Composable
private fun ModeButton(state: UiseRichTextEditorState) {
    val menu = remember { ToolbarMenuState() }
    Box(Modifier.menuButton(menu)) {
        ToolbarIconButton(stringResource(R.string.uise_editor_mode), modeIcon(state.mode), enabled = true, onClick = menu::onButtonClick)
        DropdownMenu(expanded = menu.open, onDismissRequest = { menu.onDismissRequest() }, properties = MenuProperties) {
            for (mode in UiseEditingMode.entries) {
                ChoiceItem(stringResource(modeLabel(mode)), modeIcon(mode), selected = mode == state.mode) {
                    menu.close()
                    state.switchMode(mode)
                }
            }
        }
    }
}

/** Heading opens a menu of the levels (desktop `messageeditortoolbar.cpp:288-304`). */
@Composable
private fun HeadingButton(
    actions: ToolbarActions,
    afterClick: () -> Unit,
) {
    val menu = remember { ToolbarMenuState() }
    val current = actions.format.heading
    Box(Modifier.menuButton(menu)) {
        ToolbarIconButton(
            stringResource(R.string.uise_editor_heading),
            headingIcon(current),
            enabled = actions.enabled(UiseRichTextToolbarButton.Heading),
            onClick = menu::onButtonClick,
        )
        DropdownMenu(expanded = menu.open, onDismissRequest = { menu.onDismissRequest() }, properties = MenuProperties) {
            for ((level, label) in HeadingChoices) {
                ChoiceItem(stringResource(label), headingIcon(level), selected = level == current) {
                    menu.close()
                    actions.state.setHeading(level)
                    afterClick()
                }
            }
        }
    }
}

private val HeadingChoices =
    listOf(
        1 to R.string.uise_editor_heading_1,
        2 to R.string.uise_editor_heading_2,
        3 to R.string.uise_editor_heading_3,
        0 to R.string.uise_editor_normal_text,
    )

@Composable
private fun ChoiceItem(
    label: String,
    @DrawableRes icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = UiseTheme.colors
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        leadingIcon = { UiseIcon(icon, contentDescription = null) },
        colors =
            if (selected) {
                MenuDefaults.itemColors(textColor = colors.primary, leadingIconColor = colors.primary)
            } else {
                MenuDefaults.itemColors()
            },
        modifier =
            Modifier
                .semantics { this.selected = selected }
                .then(if (selected) Modifier.background(colors.primary.copy(alpha = 0.08f)) else Modifier),
    )
}

/** The ⋯ button and its grid of the buttons that do not fit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverflowButton(
    buttons: List<UiseRichTextToolbarButton>,
    actions: ToolbarActions,
) {
    val menu = remember { ToolbarMenuState() }
    Box(Modifier.menuButton(menu)) {
        ToolbarIconButton(
            stringResource(R.string.uise_editor_more),
            UiseR.drawable.uise_ic_dots,
            enabled = true,
            onClick = menu::onButtonClick,
        )
        DropdownMenu(expanded = menu.open, onDismissRequest = { menu.onDismissRequest() }, properties = MenuProperties) {
            FlowRow(
                // The padding outside the width of the columns, so that all of them fit.
                modifier = Modifier.padding(horizontal = 4.dp).widthIn(max = ToolbarButtonSize * OVERFLOW_COLUMNS),
                maxItemsInEachRow = OVERFLOW_COLUMNS,
            ) {
                for (button in buttons) ToolbarButton(button, actions) { menu.close() }
            }
        }
    }
}

private const val OVERFLOW_COLUMNS = 5
