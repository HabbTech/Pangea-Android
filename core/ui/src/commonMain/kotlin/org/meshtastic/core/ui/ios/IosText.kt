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
package org.meshtastic.core.ui.ios

import androidx.compose.ui.text.TextLayoutResult

private const val NO_BREAK_SPACE = '\u00A0'

/** A last word this long or shorter is not left on a line of its own. */
private const val SHORT_LAST_WORD = 8

/**
 * iOS does not leave a short last word alone on the last line of a title or an explanation: it brings the word before
 * it down too ("What should people / call you?", not "What should people call / you?"). This joins a short last word to
 * the one before with a no-break space, so the text breaks the same way here. Text of one or two words is left alone.
 */
fun String.iosLastLine(): String {
    val text = trimEnd()
    val lastSpace = text.lastIndexOf(' ')
    val lastWord = text.length - lastSpace - 1
    val hasThreeWords = lastSpace > 0 && text.lastIndexOf(' ', lastSpace - 1) > 0
    if (!hasThreeWords || lastWord > SHORT_LAST_WORD) return this
    return text.substring(0, lastSpace) + NO_BREAK_SPACE + text.substring(lastSpace + 1)
}

/**
 * The room, in pixels, on each side of a laid-out text's longest line. Centre-aligned text that wraps is as wide as its
 * parent here; iOS sizes it to its longest line, counting the space that line ends in. Moving the text over by this
 * much puts it where iOS does when it sits in a leading-aligned stack.
 */
fun TextLayoutResult.leadingSlack(): Int {
    val widest = (0 until lineCount).maxOfOrNull { multiParagraph.getLineWidth(it) } ?: return 0
    return ((size.width - widest) / 2).toInt().coerceAtLeast(0)
}
