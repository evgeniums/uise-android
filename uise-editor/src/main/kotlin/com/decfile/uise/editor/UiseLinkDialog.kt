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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.decfile.uise.theme.UiseTheme

/** Test tags of [UiseLinkDialog]'s fields. */
object UiseLinkDialogTags {
    const val TEXT = "uise-link-text"
    const val ADDRESS = "uise-link-address"
}

/**
 * The default dialog for a link: its text and its address. It starts from [request], as
 * [UiseRichTextEditorState.linkRequest] gives it; the address field has the focus. [onConfirm] gets the address
 * and the text, for [UiseRichTextEditorState.insertLink]. An address without a scheme gets one there.
 */
@Composable
fun UiseLinkDialog(
    request: UiseLinkRequest,
    onConfirm: (url: String, title: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable(request) { mutableStateOf(request.title) }
    var url by rememberSaveable(request) { mutableStateOf(request.url.orEmpty()) }
    val address = remember { FocusRequester() }
    LaunchedEffect(Unit) { address.requestFocus() }
    val confirm = { if (url.isNotBlank()) onConfirm(url.trim(), title) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (request.url == null) R.string.uise_editor_link_insert_title else R.string.uise_editor_link_edit_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.uise_editor_link_text)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.testTag(UiseLinkDialogTags.TEXT),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.uise_editor_link_address)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { confirm() }),
                    modifier = Modifier.focusRequester(address).testTag(UiseLinkDialogTags.ADDRESS),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = confirm, enabled = url.isNotBlank()) { Text(stringResource(R.string.uise_editor_link_apply)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.uise_editor_link_cancel)) }
        },
    )
}
