/*
 * Copyright (c) 2026 Meshtastic LLC
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package org.meshtastic.core.model.pangea

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pangea-Apple UntrustedContentTests ("Received photo formats"), on files built here byte by byte. */
class AvatarFormatTest {

    private fun box(type: String, vararg parts: ByteArray): ByteArray {
        val body = parts.fold(ByteArray(0)) { all, part -> all + part }
        val size = 8 + body.size
        return byteArrayOf((size shr 24).toByte(), (size shr 16).toByte(), (size shr 8).toByte(), size.toByte()) +
            type.encodeToByteArray() +
            body
    }

    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    /** An item list entry, version 2: flags, a 16-bit id, a protection index, then the item's type. */
    private fun item(id: Int, type: String) = box("infe", bytes(2, 0, 0, 0, 0, id, 0, 0), type.encodeToByteArray())

    /** A HEIC as an iPhone writes one: the brand, one `meta` box naming the main item and listing every item, data. */
    private fun heic(
        brand: String = "heic",
        compatible: List<String> = listOf("mif1", "heic"),
        primary: Int = 1,
        items: List<Pair<Int, String>> = listOf(1 to "hvc1", 2 to "Exif"),
        extra: ByteArray = ByteArray(0),
    ): ByteArray {
        val ftyp =
            box("ftyp", brand.encodeToByteArray(), bytes(0, 0, 0, 0), compatible.joinToString("").encodeToByteArray())
        val pitm = box("pitm", bytes(0, 0, 0, 0, 0, primary))
        val iinf =
            box("iinf", bytes(0, 0, 0, 0, 0, items.size), *items.map { item(it.first, it.second) }.toTypedArray())
        val meta = box("meta", bytes(0, 0, 0, 0), box("hdlr", ByteArray(12)), pitm, iinf)
        return ftyp + meta + box("mdat", ByteArray(32) { 7 }) + extra
    }

    @Test
    fun whatPangeaSendsIsAccepted() {
        val jpeg = bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 0x10) + "JFIF".encodeToByteArray() + ByteArray(40)
        assertEquals(AvatarFormat.Kind.JPEG, AvatarFormat.kind(jpeg))
        assertTrue(AvatarFormat.isAcceptable(jpeg))
        assertEquals(AvatarFormat.Kind.HEIC, AvatarFormat.kind(heic()))
        // A big one is written as a grid of HEVC tiles, which is still fine.
        val grid = heic(items = listOf(1 to "grid", 2 to "hvc1", 3 to "hvc1", 4 to "Exif"))
        assertEquals(AvatarFormat.Kind.HEIC, AvatarFormat.kind(grid))
        assertEquals(AvatarFormat.Kind.HEIC, AvatarFormat.kind(heic(brand = "mif1")))
    }

    @Test
    fun otherFormatsAreRefusedBeforeDecoding() {
        val png = bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) + ByteArray(40)
        val gif = "GIF89a".encodeToByteArray() + ByteArray(40)
        val tiff = bytes(0x49, 0x49, 0x2A, 0x00) + ByteArray(40)
        val bmp = "BM".encodeToByteArray() + ByteArray(40)
        val webp = "RIFF".encodeToByteArray() + ByteArray(4) + "WEBPVP8 ".encodeToByteArray() + ByteArray(40)
        for (other in listOf(png, gif, tiff, bmp, webp, ByteArray(0), bytes(0xFF, 0xD8))) {
            assertNull(AvatarFormat.kind(other))
            assertFalse(AvatarFormat.isAcceptable(other))
        }
    }

    @Test
    fun anIsoFileOfAnotherBrandIsRefused() {
        assertNull(AvatarFormat.kind(heic(brand = "avif")))
        assertNull(AvatarFormat.kind(heic(brand = "mp42")))
        // Nor anything that also calls itself AVIF.
        assertNull(AvatarFormat.kind(heic(compatible = listOf("mif1", "avif"))))
    }

    @Test
    fun anotherCodecInsideAHeicIsRefused() {
        // The same file, its image item relabelled as AV1, JPEG 2000 or JPEG.
        for (codec in listOf("av01", "j2k1", "jpeg")) {
            assertNull(AvatarFormat.kind(heic(items = listOf(1 to codec, 2 to "Exif"))), codec)
            // Or one of those alongside a real HEVC image.
            assertNull(AvatarFormat.kind(heic(items = listOf(1 to "hvc1", 2 to codec))), codec)
        }
        // The main picture has to be the HEVC image, not the metadata.
        assertNull(AvatarFormat.kind(heic(primary = 2)))
        assertNull(AvatarFormat.kind(heic(primary = 9)))
    }

    @Test
    fun aFileThatDoesNotAddUpIsRefused() {
        val whole = heic()
        // An extra box at the top, such as an image sequence.
        assertNull(AvatarFormat.kind(heic(extra = box("moov"))))
        // Cut short.
        assertNull(AvatarFormat.kind(whole.copyOf(whole.size / 2)))
        assertNull(AvatarFormat.kind(whole.copyOf(whole.size - 5)))
        // The same item listed twice, and a count that doesn't match the list.
        assertNull(AvatarFormat.kind(heic(items = listOf(1 to "hvc1", 1 to "hvc1"))))
        val miscounted = heic().also { it[it.indexOfSequence("iinf") + 9] = 5 }
        assertNull(AvatarFormat.kind(miscounted))
        // A box that claims to be bigger than the file.
        val oversized = whole.copyOf().also { it[0] = 0x7F }
        assertNull(AvatarFormat.kind(oversized))
    }

    private fun ByteArray.indexOfSequence(text: String): Int {
        val wanted = text.encodeToByteArray()
        return (0..size - wanted.size).first { start -> wanted.indices.all { this[start + it] == wanted[it] } }
    }
}
