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
package org.meshtastic.core.common.util

import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DateFormatterJvmTest {
    private lateinit var original: Locale

    @BeforeTest
    fun setUp() {
        original = Locale.getDefault()
    }

    @AfterTest
    fun tearDown() {
        Locale.setDefault(original)
    }

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute, 42).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun `the full-year numeric date writes all four digits and no seconds`() {
        Locale.setDefault(Locale.US)
        val text = DateFormatter.formatDateTimeNumericFullYear(millis(2026, 10, 18, 18, 25))
        assertTrue(text.startsWith("10/18/2026"), text)
        assertTrue(text.contains("6:25"), text)
        assertTrue(!text.contains(":42"), text)
    }

    @Test
    fun `the full-year numeric date differs from the short one only in the year`() {
        Locale.setDefault(Locale.US)
        val at = millis(2026, 12, 7, 9, 5)
        assertEquals(
            DateFormatter.formatDateTimeNumeric(at).replace("12/7/26", "12/7/2026"),
            DateFormatter.formatDateTimeNumericFullYear(at),
        )
    }

    @Test
    fun `a locale that already writes the year in full is left as it is`() {
        Locale.setDefault(Locale.GERMANY)
        val at = millis(2026, 12, 7, 9, 5)
        val text = DateFormatter.formatDateTimeNumericFullYear(at)
        assertTrue(text.contains("2026"), text)
        assertTrue(!text.contains("202626"), text)
    }
}
