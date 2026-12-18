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

package com.decfile.uise.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

private enum class ThemeMode(val title: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
}

/** The components the catalog shows. Add a prototype here when it is added to uise. */
private enum class CatalogEntry(val title: String, val summary: String) {
    Album("Album", "The images of a message as tiles"),
    Attach("Attach and send", "The screen before files are sent"),
    AudioPlayer("Audio player", "The bar of what is playing"),
    Avatar("Avatar", "Initials, image, presence dot"),
    AvatarStack("Avatar stack", "Overlapping avatars with a count"),
    Badge("Badge", "A count in four colours"),
    Calendar("Calendar", "A day or a range of days, in a sheet with tabs"),
    CallBar("Call bar", "The bar of a running call"),
    Emoji("Emoji picker", "A panel in a sheet and a bar of reactions"),
    Icons("Icons", "Tabler icons as vector drawables"),
    ImageCropper("Image cropper", "A picture placed under a mask and cut"),
    ImageViewer("Image viewer", "Zoom, swipe, strip, paging and closing"),
    LetterIndex("Letter index", "Jumping through a sorted list"),
    ListRow("List row", "Rows and section headers"),
    Markdown("Markdown", "Formatted message text, links and large emoji"),
    NoticeCard("Notice card", "Something that needs an action"),
    QrCode("QR code", "Text drawn as a code"),
    QrScanner("QR scanner", "Camera, torch, image and permission"),
    RichTextEditor("Rich-text editor", "A formatted text field and its toolbar"),
    SearchField("Search field", "Pill-shaped, with a clear button"),
    TypingIndicator("Typing indicator", "Running dots before a line of text"),
    VoiceRecorder("Voice recorder", "Hold to record, slide to lock or cancel"),
    WaveformBar("Waveform bar", "Played and unplayed, seek and crop"),
}

@Composable
fun CatalogApp() {
    var themeMode by rememberSaveable { mutableStateOf(ThemeMode.System) }
    var palette by rememberSaveable { mutableStateOf(CatalogPalette.Neutral) }
    var dynamicColor by rememberSaveable { mutableStateOf(false) }
    var fontScale by rememberSaveable { mutableFloatStateOf(1f) }
    var rightToLeft by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<CatalogEntry?>(null) }

    val dark =
        when (themeMode) {
            ThemeMode.System -> isSystemInDarkTheme()
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }

    // The slider multiplies the font scale chosen in the system settings.
    val base = LocalDensity.current
    val direction = if (rightToLeft) LayoutDirection.Rtl else LocalLayoutDirection.current
    CompositionLocalProvider(
        LocalDensity provides Density(base.density, base.fontScale * fontScale),
        LocalLayoutDirection provides direction,
    ) {
        UiseTheme(darkTheme = dark, dynamicColor = dynamicColor, colors = palette.colors(dark)) {
            Surface(modifier = Modifier.fillMaxSize(), color = UiseTheme.colors.background) {
                val entry = selected
                BackHandler(enabled = entry != null) { selected = null }
                Column(modifier = Modifier.safeDrawingPadding()) {
                    if (entry == null) {
                        CatalogHome(
                            themeMode = themeMode,
                            onThemeMode = { themeMode = it },
                            palette = palette,
                            onPalette = { palette = it },
                            dynamicColor = dynamicColor,
                            onDynamicColor = { dynamicColor = it },
                            fontScale = fontScale,
                            onFontScale = { fontScale = it },
                            rightToLeft = rightToLeft,
                            onRightToLeft = { rightToLeft = it },
                            onOpen = { selected = it },
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { selected = null }) { Text("Back") }
                            Text(text = entry.title, style = UiseTheme.typography.material.titleLarge)
                        }
                        when (entry) {
                            CatalogEntry.Album -> AlbumScreen()
                            CatalogEntry.Attach -> AttachScreen()
                            CatalogEntry.AudioPlayer -> AudioPlayerScreen()
                            CatalogEntry.Avatar -> AvatarScreen()
                            CatalogEntry.AvatarStack -> AvatarStackScreen()
                            CatalogEntry.Badge -> BadgeScreen()
                            CatalogEntry.Calendar -> CalendarScreen()
                            CatalogEntry.CallBar -> CallBarScreen()
                            CatalogEntry.Emoji -> EmojiPickerScreen()
                            CatalogEntry.Icons -> IconsScreen()
                            CatalogEntry.ImageCropper -> ImageCropperScreen()
                            CatalogEntry.ImageViewer -> ImageViewerScreen()
                            CatalogEntry.LetterIndex -> LetterIndexScreen()
                            CatalogEntry.ListRow -> ListRowScreen()
                            CatalogEntry.Markdown -> MarkdownScreen()
                            CatalogEntry.NoticeCard -> NoticeCardScreen()
                            CatalogEntry.QrCode -> QrCodeScreen()
                            CatalogEntry.QrScanner -> QrScannerScreen()
                            CatalogEntry.RichTextEditor -> RichTextEditorScreen()
                            CatalogEntry.SearchField -> SearchFieldScreen()
                            CatalogEntry.TypingIndicator -> TypingIndicatorScreen()
                            CatalogEntry.VoiceRecorder -> VoiceRecorderScreen()
                            CatalogEntry.WaveformBar -> WaveformBarScreen()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogHome(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    palette: CatalogPalette,
    onPalette: (CatalogPalette) -> Unit,
    dynamicColor: Boolean,
    onDynamicColor: (Boolean) -> Unit,
    fontScale: Float,
    onFontScale: (Float) -> Unit,
    rightToLeft: Boolean,
    onRightToLeft: (Boolean) -> Unit,
    onOpen: (CatalogEntry) -> Unit,
) {
    val spacing = UiseTheme.spacing
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(text = "uise catalog", style = UiseTheme.typography.material.headlineMedium)

        SectionTitle("Theme")
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            ThemeMode.entries.forEach {
                FilterChip(selected = themeMode == it, onClick = { onThemeMode(it) }, label = { Text(it.title) })
            }
        }
        SectionTitle("Palette")
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            CatalogPalette.entries.forEach {
                FilterChip(selected = palette == it, onClick = { onPalette(it) }, label = { Text(it.title) })
            }
        }
        SwitchRow("Dynamic colour (Android 12+)", dynamicColor, onDynamicColor)
        SwitchRow("Right to left", rightToLeft, onRightToLeft)
        SectionTitle("Font scale: ${"%.2f".format(fontScale)} x system")
        Slider(value = fontScale, onValueChange = onFontScale, valueRange = 0.8f..2f)

        HorizontalDivider()
        SectionTitle("Components")
        CatalogEntry.entries.forEach {
            ListItem(
                headlineContent = { Text(it.title) },
                supportingContent = { Text(it.summary) },
                modifier = Modifier.clickable { onOpen(it) },
            )
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = UiseTheme.typography.material.titleSmall,
        color = UiseTheme.colors.onSurfaceVariant,
    )
}
