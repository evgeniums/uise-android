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

package com.decfile.uise.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

/** Defaults of [UiseSearchField]. */
object UiseSearchFieldDefaults {
    val MinHeight = 48.dp
}

/**
 * A pill-shaped search field of one line, with a button that clears it.
 *
 * @param placeholder shown while [value] is empty.
 * @param trailing actions at the end of the field, inside the pill.
 * @param onSearch the search key of the keyboard.
 * @param onClear the clear button was pressed, after [onValueChange] got the empty string. Deleting the text with
 * the keyboard does not call it.
 */
@Composable
fun UiseSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    enabled: Boolean = true,
    onClear: (() -> Unit)? = null,
) {
    val colors = UiseTheme.colors
    val textStyle = UiseTheme.typography.material.bodyLarge.copy(color = UiseTheme.colors.onSurface)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        decorationBox = { field ->
            SearchPill(value, placeholder, textStyle, trailing, enabled, clear = {
                onValueChange("")
                onClear?.invoke()
            }, field)
        },
    )
}

/**
 * The [UiseSearchField] of a caller that holds the cursor with the text, to put it where a text the caller changed
 * itself ends, a suggestion that was picked for one.
 */
@Composable
fun UiseSearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    enabled: Boolean = true,
    onClear: (() -> Unit)? = null,
) {
    val colors = UiseTheme.colors
    val textStyle = UiseTheme.typography.material.bodyLarge.copy(color = UiseTheme.colors.onSurface)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        decorationBox = { field ->
            SearchPill(value.text, placeholder, textStyle, trailing, enabled, clear = {
                onValueChange(TextFieldValue())
                onClear?.invoke()
            }, field)
        },
    )
}

/** The pill around the [field] that holds [text]: the icon, the placeholder, the clear button and [trailing]. */
@Composable
private fun SearchPill(
    text: String,
    placeholder: String,
    textStyle: TextStyle,
    trailing: (@Composable RowScope.() -> Unit)?,
    enabled: Boolean,
    clear: () -> Unit,
    field: @Composable () -> Unit,
) {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    Row(
        modifier =
            Modifier
                .heightIn(min = UiseSearchFieldDefaults.MinHeight)
                .background(colors.surfaceContainerHigh, CircleShape)
                .alpha(if (enabled) 1f else UiseListRowDefaults.DisabledAlpha)
                .padding(start = spacing.lg, end = if (text.isEmpty() && trailing == null) spacing.lg else spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UiseIcon(R.drawable.uise_ic_search, contentDescription = null, tint = colors.onSurfaceVariant)
        Box(modifier = Modifier.weight(1f).padding(vertical = spacing.sm)) {
            if (text.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle.directedByContent(),
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            field()
        }
        if (text.isNotEmpty()) {
            IconButton(
                onClick = clear,
                enabled = enabled,
            ) {
                UiseIcon(
                    R.drawable.uise_ic_x,
                    contentDescription = stringResource(R.string.uise_search_clear),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke(this)
    }
}
