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

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import kotlin.math.floor
import kotlin.math.min
import com.decfile.uise.R as UiseR

/** Defaults of [UiseQrCode]. */
object UiseQrCodeDefaults {
    /** The quiet zone, in modules, that the QR specification asks for. */
    const val QUIET_ZONE = 4

    // Not theme colours, on purpose: many scanners cannot read light modules on a dark ground,
    // so a code is black on white in every theme.
    val ModuleColor = Color.Black
    val PlateColor = Color.White

    internal val TooLongIconSize = 48.dp
}

/**
 * A square QR code of [data]: black modules on a white plate, in light and dark theme alike.
 *
 * @param quietZone the white margin around the code, in modules. Scanners need it when the surroundings are dark.
 * @param contentDescription what a screen reader says.
 * @param tooLong shown instead of the code when [data] does not fit one.
 */
@Composable
fun UiseQrCode(
    data: ByteArray,
    modifier: Modifier = Modifier,
    ecc: UiseQrEcc = UiseQrEcc.Medium,
    quietZone: Int = UiseQrCodeDefaults.QUIET_ZONE,
    contentDescription: String? = stringResource(R.string.uise_qr_code),
    tooLong: @Composable (UiseQrEncodeResult.TooLong) -> Unit = { UiseQrTooLong() },
) {
    require(quietZone >= 0) { "quietZone must not be negative: $quietZone" }
    val encoded = remember(Content(data.copyOf()), ecc) { uiseQrEncode(data, ecc) }
    when (encoded) {
        is UiseQrEncodeResult.TooLong -> tooLong(encoded)
        is UiseQrEncodeResult.Success -> QrPlate(encoded.matrix, quietZone, contentDescription, modifier)
    }
}

/** [UiseQrCode] of the UTF-8 bytes of [text]. */
@Composable
fun UiseQrCode(
    text: String,
    modifier: Modifier = Modifier,
    ecc: UiseQrEcc = UiseQrEcc.Medium,
    quietZone: Int = UiseQrCodeDefaults.QUIET_ZONE,
    contentDescription: String? = stringResource(R.string.uise_qr_code),
    tooLong: @Composable (UiseQrEncodeResult.TooLong) -> Unit = { UiseQrTooLong() },
) {
    UiseQrCode(text.encodeToByteArray(), modifier, ecc, quietZone, contentDescription, tooLong)
}

/** What [UiseQrCode] shows for data that does not fit: a square, taller only when [text] needs the room. */
@Composable
fun UiseQrTooLong(modifier: Modifier = Modifier, text: String = stringResource(R.string.uise_qr_too_long)) {
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxWidth)
                    .background(UiseTheme.colors.surfaceContainerHigh, UiseTheme.shapes.mediumShape)
                    .padding(UiseTheme.spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm, Alignment.CenterVertically),
        ) {
            UiseIcon(
                UiseR.drawable.uise_ic_qrcode_off,
                contentDescription = null,
                size = UiseQrCodeDefaults.TooLongIconSize,
                tint = UiseTheme.colors.onSurfaceVariant,
            )
            Text(
                text = text,
                style = UiseTheme.typography.material.bodyMedium,
                color = UiseTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The code as a bitmap, black on white, for sharing or saving.
 *
 * @param modulePx the side of one module in pixels.
 */
fun UiseQrMatrix.toBitmap(modulePx: Int = 8, quietZone: Int = UiseQrCodeDefaults.QUIET_ZONE): Bitmap {
    require(modulePx > 0) { "modulePx must be positive: $modulePx" }
    require(quietZone >= 0) { "quietZone must not be negative: $quietZone" }
    val side = (size + 2 * quietZone) * modulePx
    val pixels =
        IntArray(side * side) { i ->
            val x = i % side / modulePx - quietZone
            val y = i / side / modulePx - quietZone
            if (get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    val bitmap = createBitmap(side, side)
    bitmap.setPixels(pixels, 0, side, 0, 0, side, side)
    return bitmap
}

@Composable
private fun QrPlate(matrix: UiseQrMatrix, quietZone: Int, description: String?, modifier: Modifier) {
    val cornerRadius = UiseTheme.shapes.medium
    val semantics =
        if (description == null) {
            Modifier
        } else {
            Modifier.semantics {
                contentDescription = description
                role = Role.Image
            }
        }
    Canvas(modifier = modifier.aspectRatio(1f).then(semantics)) {
        val modules = matrix.size + 2 * quietZone
        // Whole pixels per module keep the edges sharp; a code that is smaller than that is scaled.
        val fit = min(size.width, size.height) / modules
        val module = if (fit >= 1f) floor(fit) else fit
        val side = module * modules
        val left = floor((size.width - side) / 2)
        val top = floor((size.height - side) / 2)

        // The corners are rounded inside the quiet zone only, so that they never cut a module.
        val radius = min(cornerRadius.toPx(), quietZone * module)
        drawRoundRect(UiseQrCodeDefaults.PlateColor, Offset(left, top), Size(side, side), CornerRadius(radius))

        val originX = left + quietZone * module
        val originY = top + quietZone * module
        for (y in 0 until matrix.size) {
            var x = 0
            while (x < matrix.size) {
                if (!matrix[x, y]) {
                    x++
                    continue
                }
                val start = x
                while (x < matrix.size && matrix[x, y]) x++
                drawRect(
                    color = UiseQrCodeDefaults.ModuleColor,
                    topLeft = Offset(originX + start * module, originY + y * module),
                    size = Size((x - start) * module, module),
                )
            }
        }
    }
}

/** A byte array compared by its content, as a `remember` key. */
private class Content(private val bytes: ByteArray) {
    override fun equals(other: Any?): Boolean = other is Content && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = bytes.contentHashCode()
}
