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

package com.decfile.uise.qr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.decfile.uise.theme.UiseTheme

/** The size of the pretended camera frame, and where in it the pretended code is. */
private const val FRAME = 1000
private const val CODE_FROM = 320f
private const val CODE_TO = 680f

/** [UiseQrScannerLayout] while scanning: with all buttons, and after a code was found. */
@Composable
internal fun UiseQrScannerGallery() {
    val found =
        UiseQrFound(
            corners =
                listOf(
                    UiseQrPoint(CODE_FROM, CODE_FROM),
                    UiseQrPoint(CODE_TO, CODE_FROM),
                    UiseQrPoint(CODE_TO, CODE_TO),
                    UiseQrPoint(CODE_FROM, CODE_TO),
                ),
            imageWidth = FRAME,
            imageHeight = FRAME,
        )
    Surface(color = UiseTheme.colors.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            UiseQrScannerLayout(
                state =
                    UiseQrScannerUiState(UiseQrScannerStatus.Scanning, torchOn = false, canSwitchCamera = true),
                modifier = Modifier.fillMaxWidth().height(352.dp),
            ) {
                FakeCamera()
            }
            UiseQrScannerLayout(
                state =
                    UiseQrScannerUiState(
                        UiseQrScannerStatus.Scanning,
                        torchOn = true,
                        found = found,
                        imageNotRecognized = true,
                    ),
                modifier = Modifier.fillMaxWidth().height(352.dp),
            ) {
                FakeCamera()
            }
        }
    }
}

/** [UiseQrScannerLayout] without a camera picture: permission, no camera and a camera that fails. */
@Composable
internal fun UiseQrScannerStatesGallery() {
    Surface(color = UiseTheme.colors.outlineVariant) {
        Column(verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs)) {
            UiseQrScannerStatus.entries.filter { it != UiseQrScannerStatus.Scanning }.forEach { status ->
                UiseQrScannerLayout(
                    state =
                        UiseQrScannerUiState(
                            status = status,
                            imageNotRecognized = status == UiseQrScannerStatus.NoCamera,
                        ),
                    modifier = Modifier.fillMaxWidth().height(304.dp),
                )
            }
        }
    }
}

/** A stand-in for the camera picture, with a code that fills the frame as [CODE_FROM] to [CODE_TO] say. */
@Composable
private fun FakeCamera() {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.DarkGray, Color.Gray))),
        contentAlignment = Alignment.Center,
    ) {
        // The frame is square and fills the view, as a camera picture does.
        val frame = max(maxWidth, maxHeight)
        val code = frame * ((CODE_TO - CODE_FROM) / FRAME)
        Box(
            modifier = Modifier.requiredSize(code + 24.dp).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            UiseQrCode("Hello, world", Modifier.requiredSize(code), quietZone = 0)
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseQrScannerGalleryPreview() {
    UiseTheme { UiseQrScannerGallery() }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar", heightDp = 1540)
@Composable
private fun UiseQrScannerStatesGalleryPreview() {
    UiseTheme { UiseQrScannerStatesGallery() }
}
