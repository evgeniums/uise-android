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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

/** [UiseNoticeCard] with a short text, without a body, and with long texts and labels. */
@Composable
internal fun UiseNoticeCardGallery() {
    val spacing = UiseTheme.spacing
    Surface(color = UiseTheme.colors.surface) {
        Column(modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            UiseNoticeCard(
                icon = painterResource(R.drawable.uise_ic_key),
                title = "Remember your passphrase?",
                body = "Check it now, while you can still change it.",
                actionLabel = "Check",
                onAction = {},
                dismissLabel = "Later",
                onDismiss = {},
            )
            UiseNoticeCard(
                icon = painterResource(R.drawable.uise_ic_cloud_download),
                title = "Update available",
                body = null,
                actionLabel = "Update",
                onAction = {},
                dismissLabel = "Later",
                onDismiss = {},
            )
            UiseNoticeCard(
                icon = painterResource(R.drawable.uise_ic_alert_triangle),
                title = "A very long title of a notice that has to wrap onto a second line to be read",
                body = "A body that is long as well. It explains what happened, why it matters and what can be done " +
                    "about it, and none of it may be cut off.",
                actionLabel = "A rather long action label",
                onAction = {},
                dismissLabel = "Remind me some other time",
                onDismiss = {},
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseNoticeCardGalleryPreview() {
    UiseTheme { UiseNoticeCardGallery() }
}
