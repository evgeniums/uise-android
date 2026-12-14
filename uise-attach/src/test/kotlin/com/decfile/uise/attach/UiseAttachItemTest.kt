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

package com.decfile.uise.attach

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiseAttachItemTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        StubProvider.entries.clear()
        Robolectric.buildContentProvider(StubProvider::class.java).create(Authority)
        val types = shadowOf(MimeTypeMap.getSingleton())
        types.addExtensionMimeTypeMapping("pdf", "application/pdf")
        types.addExtensionMimeTypeMapping("png", "image/png")
    }

    private fun file(name: String, bytes: ByteArray): File = File(context.cacheDir, name).apply { writeBytes(bytes) }

    private fun entry(
        path: String,
        content: File?,
        name: String? = null,
        type: String? = null,
        size: Long? = null,
    ): Uri {
        StubProvider.entries[path] = StubProvider.Entry(content, name, type, size)
        return Uri.Builder().scheme("content").authority(Authority).appendPath(path).build()
    }

    private fun read(uri: Uri): UiseAttachItem? = runBlocking { readUiseAttachItem(context, uri) }

    @Test
    fun nameTypeAndSizeComeFromTheProvider() {
        val uri = entry("1", file("a", ByteArray(3)), name = "report.pdf", type = "application/pdf", size = 2048)

        assertEquals(UiseAttachItem(uri, "report.pdf", "application/pdf", 2048), read(uri))
    }

    @Test
    fun whatTheProviderDoesNotSayIsFoundElsewhere() {
        val uri = entry("folder/scan.pdf", file("a", ByteArray(5)))

        assertEquals(UiseAttachItem(uri, "scan.pdf", "application/pdf", 5), read(uri))
    }

    @Test
    fun anUnknownTypeIsBytes() {
        val uri = entry("1", file("a", ByteArray(1)), name = "notes.zzz")

        assertEquals("application/octet-stream", read(uri)?.mimeType)
    }

    @Test
    fun aNameFromOutsideCannotLeaveADirectory() {
        val climbing = entry("1", file("a", ByteArray(1)), name = "../../databases/x")
        val dots = entry("2", file("b", ByteArray(1)), name = "..")

        assertEquals(".._.._databases_x", read(climbing)?.name)
        assertEquals("2", read(dots)?.name)
    }

    @Test
    fun whatCannotBeOpenedIsNoItem() {
        assertNull(read(entry("1", null, name = "gone.pdf")))
        assertNull(read(Uri.parse("https://example.com/a.png")))
    }

    @Test
    fun anImageHasTheSizeItIsShownAt() {
        val png = file("a.png", ByteArray(0))
        png.outputStream().use {
            Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        val turned = file("b.jpg", ByteArray(0))
        turned.outputStream().use {
            Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        ExifInterface(turned).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val plain = read(entry("1", png, name = "a.png", type = "image/png"))!!
        val rotated = read(entry("2", turned, name = "b.jpg", type = "image/jpeg"))!!

        assertEquals(40 to 20, plain.width to plain.height)
        assertEquals(20 to 40, rotated.width to rotated.height)
    }

    @Test
    fun aBrokenImageHasNoSize() {
        val item = read(entry("1", file("a", ByteArray(16)), name = "a.png", type = "image/png"))!!

        assertEquals(0 to 0, item.width to item.height)
    }

    @Test
    fun aFileUriIsReadToo() {
        val content = file("plain.pdf", ByteArray(7))

        val item = read(Uri.fromFile(content))!!

        assertEquals(listOf("plain.pdf", "application/pdf", 7L), listOf(item.name, item.mimeType, item.size))
    }

    private companion object {
        const val Authority = "uise.test"
    }
}

class StubProvider : ContentProvider() {
    class Entry(val content: File?, val name: String?, val type: String?, val size: Long?)

    private fun entry(uri: Uri): Entry? = entries[uri.pathSegments.single()]

    override fun onCreate(): Boolean = true

    override fun query(uri: Uri, projection: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? {
        val entry = entry(uri) ?: return null
        return MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)).apply {
            addRow(arrayOf<Any?>(entry.name, entry.size))
        }
    }

    override fun getType(uri: Uri): String? = entry(uri)?.type

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val content = entry(uri)?.content ?: throw FileNotFoundException(uri.toString())
        return ParcelFileDescriptor.open(content, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int = 0

    companion object {
        val entries = mutableMapOf<String, Entry>()
    }
}
