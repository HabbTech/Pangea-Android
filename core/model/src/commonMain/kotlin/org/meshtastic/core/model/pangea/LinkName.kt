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
@file:Suppress("MagicNumber")

package org.meshtastic.core.model.pangea

/**
 * A name that came in a link or QR code, made safe to show in a question such as "Add Alice (@4KQ2-F9MX) as a contact?"
 * (Pangea-Apple `NewMessageSheet.oneLineName`). Anyone can make a link with any name in it, so the name is kept to one
 * short line: it can't push the real code out of view, reorder it, or draw over it.
 */
object LinkName {
    /** Characters shown of a link's name. */
    const val CHARACTERS = 40

    /** The most UTF-16 units they may take. Catches a few characters each carrying a great many combining marks. */
    const val UTF16_UNITS = 80

    /**
     * Combining marks kept on one character. Vietnamese and Thai use up to two, and a few scripts stack three; past
     * that they're only there to draw far above or below the line.
     */
    const val MARKS_PER_CHARACTER = 3

    private const val SPACE = 0x20
    private const val KEYCAP = 0x20E3
    private const val ELLIPSIS = "…"

    /**
     * [name] on one line: line breaks, tabs and other control characters become spaces, direction overrides are
     * dropped, stacked accents are trimmed, characters drawn far outside a line of text are dropped, runs of spaces are
     * collapsed, and a name past either limit is cut with "…".
     *
     * The iPhone app composes the name first (NFC), so a letter typed with a separate accent counts as one character
     * with no marks. Kotlin common has no normaliser, so here that accent counts as one of the letter's three.
     */
    @Suppress("CyclomaticComplexMethod")
    fun oneLine(name: String): String {
        val kept = ArrayList<Int>(minOf(name.length, UTF16_UNITS * 2))
        var marks = 0
        for (cp in CodePoints.codePoints(name)) {
            if (isBidiControl(cp) || drawsOutsideTheLine(cp)) continue
            when (UnicodeProps.category(cp)) {
                CharCategory.CONTROL,
                CharCategory.LINE_SEPARATOR,
                CharCategory.PARAGRAPH_SEPARATOR,
                -> {
                    kept += SPACE
                    marks = 0
                }

                // Variation selectors pick emoji or text style and draw nothing, so they stay.
                CharCategory.NON_SPACING_MARK ->
                    if (isVariationSelector(cp)) {
                        kept += cp
                    } else {
                        marks++
                        if (marks <= MARKS_PER_CHARACTER) kept += cp
                    }

                // Enclosing marks draw a circle or box around everything before them. Only the keycap of 1️⃣ stays.
                CharCategory.ENCLOSING_MARK -> if (cp == KEYCAP) kept += cp

                // Neither starts a new character, so the count of marks carries on past them: a joiner between
                // accents can't be used to stack more.
                CharCategory.COMBINING_SPACING_MARK,
                CharCategory.FORMAT,
                -> kept += cp

                CharCategory.SURROGATE -> Unit

                else -> {
                    kept += cp
                    marks = 0
                }
            }
        }
        val flat = words(kept).joinToString(" ")
        val shown = StringBuilder()
        var characters = 0
        var index = 0
        while (index < flat.length) {
            val end = graphemeEnd(flat, index)
            if (characters >= CHARACTERS || shown.length + (end - index) > UTF16_UNITS) {
                return shown.toString().trim(' ') + ELLIPSIS
            }
            shown.append(flat, index, end)
            characters++
            index = end
        }
        return shown.toString()
    }

    private fun words(scalars: List<Int>): List<String> {
        val words = ArrayList<String>()
        val word = StringBuilder()
        for (cp in scalars) {
            if (UnicodeProps.isWhitespace(cp)) {
                if (word.isNotEmpty()) {
                    words += word.toString()
                    word.clear()
                }
            } else {
                CodePoints.appendCodePoint(word, cp)
            }
        }
        if (word.isNotEmpty()) words += word.toString()
        return words
    }

    /** Unicode `Bidi_Control`: the marks, embeddings, overrides and isolates that change the order text is drawn in. */
    private fun isBidiControl(cp: Int): Boolean =
        cp == 0x061C || cp == 0x200E || cp == 0x200F || cp in 0x202A..0x202E || cp in 0x2066..0x2069

    private fun isVariationSelector(cp: Int): Boolean =
        cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF || cp in 0x180B..0x180D || cp == 0x180F

    /**
     * Characters that draw far wider or taller than a line of text: the long Arabic honorific ligatures, the two- and
     * three-em dashes, cuneiform, and the controls that stack Egyptian hieroglyphs. None belongs in a person's name.
     */
    private fun drawsOutsideTheLine(cp: Int): Boolean = cp == 0xFDFA ||
        cp == 0xFDFB ||
        cp == 0xFDFD ||
        cp == 0x2E3A ||
        cp == 0x2E3B ||
        cp in 0x12000..0x1254F ||
        cp in 0x13430..0x1345F
}
