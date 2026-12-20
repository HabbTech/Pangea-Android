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

/** Platform-agnostic Date formatter utility. */
// One function per format the app shows.
@Suppress("TooManyFunctions")
expect object DateFormatter {
    /** Formats a timestamp into a relative "time ago" string. */
    fun formatRelativeTime(timestampMillis: Long): String

    /** Formats a timestamp into a localized date and time string. */
    fun formatDateTime(timestampMillis: Long): String

    /**
     * Formats a timestamp into a short date or time string.
     *
     * Typically shows time if within the last 24 hours, otherwise the date.
     */
    fun formatShortDate(timestampMillis: Long): String

    /** Formats a timestamp into a localized time string (HH:mm). */
    fun formatTime(timestampMillis: Long): String

    /** Formats a timestamp into a localized time string with seconds (HH:mm:ss). */
    fun formatTimeWithSeconds(timestampMillis: Long): String

    /** Formats a timestamp into a localized date string. */
    fun formatDate(timestampMillis: Long): String

    /** Formats a timestamp into a localized short date and medium time string. */
    fun formatDateTimeShort(timestampMillis: Long): String

    /**
     * An abbreviated date with its year and a short time ("Dec 7, 2026, 1:09 PM"), as iOS's `.abbreviated, .shortened`.
     */
    fun formatDateTimeAbbreviated(timestampMillis: Long): String

    /** A numeric date and a short time, without seconds ("10/22/26, 12:29 AM"), as iOS's `.numeric, .shortened`. */
    fun formatDateTimeNumeric(timestampMillis: Long): String

    /**
     * [formatDateTimeNumeric] with the year in full ("10/18/2026, 6:25 PM"), which is how the iPhone app's node list
     * writes when a radio was last heard.
     */
    fun formatDateTimeNumericFullYear(timestampMillis: Long): String

    /** The month and year of a timestamp, spelled out in the user's language ("October 2026"): a calendar's title. */
    fun formatMonthYear(timestampMillis: Long): String

    /** The weekdays' short names in the user's language, Sunday first ("Sun", "Mon", …): a calendar's column heads. */
    fun shortWeekdayNames(): List<String>

    /** Whether the user's clock is 24-hour, so a time picker offers 0–23 rather than 1–12 with AM and PM. */
    fun is24HourClock(): Boolean
}
