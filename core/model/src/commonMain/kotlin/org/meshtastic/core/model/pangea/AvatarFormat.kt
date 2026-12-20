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
@file:Suppress("MagicNumber", "ReturnCount")

package org.meshtastic.core.model.pangea

/**
 * What a profile photo's own bytes say it is (Pangea-Apple `PhotoCompressor.avatarType`). A photo comes from someone
 * else's phone, and a platform's image decoder reads dozens of formats, each its own parser; only the two Pangea writes
 * are let near it: JPEG (Android and desktop) and HEIC holding nothing but HEVC images (iPhone). Checked before
 * anything decodes the data.
 */
object AvatarFormat {
    enum class Kind {
        JPEG,
        HEIC,
    }

    /** The brands Apple's HEIC encoder writes. */
    private val heicBrands = setOf("heic", "heix", "mif1")

    /**
     * The kinds of item Apple's HEIC encoder writes: HEVC images, a grid of them, and metadata. A HEIF file can hold
     * images in other codecs (AV1, JPEG 2000…) under the same brand.
     */
    private val heicItemTypes = setOf("hvc1", "grid", "Exif", "mime")

    /** The boxes Apple writes at the top of the file: the brand, the item list, and the image data. */
    private val topBoxes = setOf("ftyp", "meta", "mdat", "free", "skip")

    private const val BRAND_PROBE = 12

    fun isAcceptable(data: ByteArray): Boolean = kind(data) != null

    fun kind(data: ByteArray): Kind? {
        if (data.size >= 3 && u8(data, 0) == 0xFF && u8(data, 1) == 0xD8 && u8(data, 2) == 0xFF) return Kind.JPEG
        if (
            data.size >= BRAND_PROBE && ascii(data, 4) == "ftyp" && ascii(data, 8) in heicBrands && holdsOnlyHevc(data)
        ) {
            return Kind.HEIC
        }
        return null
    }

    /**
     * Whether a HEIF file holds nothing but [heicItemTypes], with an HEVC image (or a grid of them) as its main
     * picture. Read from the file's own item list.
     */
    internal fun holdsOnlyHevc(data: ByteArray): Boolean {
        val top = boxes(data, 0, data.size) ?: return false
        val brand = top.firstOrNull() ?: return false
        if (brand.type != "ftyp" || brand.end - brand.start < 8 || top.any { it.type !in topBoxes }) return false
        // Nor anything that also calls itself AVIF.
        var offset = brand.start + 8
        while (offset + 4 <= brand.end) {
            val compatible = ascii(data, offset)
            if (compatible == "avif" || compatible == "avis") return false
            offset += 4
        }
        // One `meta` box (version and flags, then boxes), with one item list and one main item.
        val meta = top.singleOrNull { it.type == "meta" } ?: return false
        if (meta.end - meta.start < 4) return false
        val inside = boxes(data, meta.start + 4, meta.end) ?: return false
        val list = inside.singleOrNull { it.type == "iinf" } ?: return false
        val primaryBox = inside.singleOrNull { it.type == "pitm" } ?: return false
        val items = itemTypes(data, list) ?: return false
        val primary = primaryItem(data, primaryBox) ?: return false
        return items.values.all { it in heicItemTypes } && items[primary] in setOf("hvc1", "grid")
    }

    private class Box(val type: String, val start: Int, val end: Int)

    /** The boxes laid end to end between [from] and [until] (type, and where the bytes after the header are). */
    private fun boxes(data: ByteArray, from: Int, until: Int): List<Box>? {
        val found = ArrayList<Box>()
        var offset = from
        while (offset < until) {
            val remaining = until - offset
            if (remaining < 8) return null
            var size = number(data, offset, 4)
            var header = 8
            if (size == 1L) {
                // The size follows as 64 bits.
                if (remaining < 16) return null
                size = number(data, offset + 8, 8)
                if (size < 0 || size > remaining) return null
                header = 16
            } else if (size == 0L) {
                // Runs to the end.
                size = remaining.toLong()
            }
            if (size < header || size > remaining) return null
            found += Box(ascii(data, offset + 4), offset + header, offset + size.toInt())
            offset += size.toInt()
        }
        return found
    }

    /** Item id to item type, from an `iinf` box. Null if an entry is malformed, too old to name its type, or twice. */
    private fun itemTypes(data: ByteArray, list: Box): Map<Long, String>? {
        val length = list.end - list.start
        if (length < 6) return null
        val countSize = if (u8(data, list.start) == 0) 2 else 4
        if (length < 4 + countSize) return null
        val entries = boxes(data, list.start + 4 + countSize, list.end) ?: return null
        if (entries.size.toLong() != number(data, list.start + 4, countSize)) return null
        val types = HashMap<Long, String>()
        for (entry in entries) {
            // Version 2 and 3 name the type: id (2 or 4 bytes), protection index (2), type (4).
            if (entry.type != "infe" || entry.end - entry.start < 4) return null
            val version = u8(data, entry.start)
            if (version != 2 && version != 3) return null
            val idSize = if (version == 2) 2 else 4
            val typeOffset = entry.start + 4 + idSize + 2
            if (typeOffset + 4 > entry.end) return null
            val id = number(data, entry.start + 4, idSize)
            if (id in types) return null
            types[id] = ascii(data, typeOffset)
        }
        return types
    }

    /** The main item's id, from a `pitm` box. */
    private fun primaryItem(data: ByteArray, box: Box): Long? {
        val length = box.end - box.start
        if (length < 6) return null
        val idSize = if (u8(data, box.start) == 0) 2 else 4
        if (length < 4 + idSize) return null
        return number(data, box.start + 4, idSize)
    }

    private fun u8(data: ByteArray, at: Int): Int = data[at].toInt() and 0xFF

    /** [count] bytes from [at] read as a big-endian number. The caller checks they're there. */
    private fun number(data: ByteArray, at: Int, count: Int): Long {
        var value = 0L
        for (i in 0 until count) value = (value shl 8) or u8(data, at + i).toLong()
        return value
    }

    private fun ascii(data: ByteArray, at: Int): String =
        buildString(4) { for (i in 0 until 4) append(u8(data, at + i).toChar()) }
}
