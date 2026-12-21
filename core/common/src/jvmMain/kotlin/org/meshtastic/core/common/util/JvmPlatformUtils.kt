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

import java.net.InetAddress
import java.time.ZoneId
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs

actual object BuildUtils {
    actual val isEmulator: Boolean = false

    actual val sdkInt: Int = 0
}

// One function per format the expect declares, plus the locale helper.
@Suppress("TooManyFunctions")
actual object DateFormatter {
    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val shortTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    private val mediumTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM)
    private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
    private val shortDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT, FormatStyle.MEDIUM)

    // A localized formatter binds the default locale of the moment it was built, and the desktop app changes the
    // default locale after this object exists (the language preference resolves in composition), so each call
    // rebinds to the current one; withLocale is a cheap copy.
    private fun DateTimeFormatter.localized(): DateTimeFormatter = withLocale(Locale.getDefault())

    actual fun formatRelativeTime(timestampMillis: Long): String {
        val deltaMillis = nowMillis - timestampMillis
        val absDeltaMillis = abs(deltaMillis)
        val suffix = if (deltaMillis >= 0) "ago" else "from now"

        return when {
            absDeltaMillis < MINUTE_MILLIS -> if (deltaMillis >= 0) "just now" else "in a moment"
            absDeltaMillis < HOUR_MILLIS -> "${absDeltaMillis / MINUTE_MILLIS}m $suffix"
            absDeltaMillis < DAY_MILLIS -> "${absDeltaMillis / HOUR_MILLIS}h $suffix"
            else -> "${absDeltaMillis / DAY_MILLIS}d $suffix"
        }
    }

    actual fun formatDateTime(timestampMillis: Long): String =
        shortDateTimeFormatter.localized().format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))

    actual fun formatShortDate(timestampMillis: Long): String {
        val isWithin24Hours = (nowMillis - timestampMillis) <= DAY_MILLIS
        val zonedDateTime = java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
        return if (isWithin24Hours) {
            shortTimeFormatter.localized().format(zonedDateTime)
        } else {
            shortDateFormatter.localized().format(zonedDateTime)
        }
    }

    actual fun formatTime(timestampMillis: Long): String =
        shortTimeFormatter.localized().format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))

    actual fun formatTimeWithSeconds(timestampMillis: Long): String =
        mediumTimeFormatter.localized().format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))

    actual fun formatDate(timestampMillis: Long): String =
        shortDateFormatter.localized().format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))

    actual fun formatDateTimeShort(timestampMillis: Long): String =
        shortDateTimeFormatter.localized().format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))

    actual fun formatDateTimeAbbreviated(timestampMillis: Long): String =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .localized()
            .format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))

    actual fun formatDateTimeNumeric(timestampMillis: Long): String =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
            .localized()
            .format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))

    actual fun formatDateTimeNumericFullYear(timestampMillis: Long): String {
        val locale = Locale.getDefault()
        // The locale's short date writes the year in two digits; widen it.
        val pattern =
            DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                FormatStyle.SHORT,
                FormatStyle.SHORT,
                IsoChronology.INSTANCE,
                locale,
            )
                .replace(TWO_DIGIT_YEAR, "yyyy")
        return DateTimeFormatter.ofPattern(pattern, locale)
            .format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))
    }

    private val TWO_DIGIT_YEAR = Regex("(?<!y)yy(?!y)")

    actual fun formatMonthYear(timestampMillis: Long): String = DateTimeFormatter.ofPattern("LLLL yyyy")
        .localized()
        .format(java.time.Instant.ofEpochMilli(timestampMillis).atZone(zoneId))

    actual fun shortWeekdayNames(): List<String> =
        java.text.DateFormatSymbols.getInstance(Locale.getDefault()).shortWeekdays.drop(1)

    // The locale's own short time pattern says it: "H" (0-23) or "h" (1-12) for the hour.
    actual fun is24HourClock(): Boolean {
        val pattern =
            java.time.format.DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                null,
                FormatStyle.SHORT,
                java.time.chrono.IsoChronology.INSTANCE,
                Locale.getDefault(),
            )
        return pattern.contains('H')
    }
}

// No ICU measurement data on the JVM, so the region table in core:common is the source. Desktop
// keeps the region of the system locale when the language preference carries none (see
// LocaleResolution.kt), so a region-less preference cannot decide the units the way it once did.
actual fun getSystemMeasurementSystem(): MeasurementSystem {
    val locale = Locale.getDefault()
    return measurementSystemOverride(locale.getUnicodeLocaleType(MEASUREMENT_SYSTEM_EXTENSION))
        ?: measurementSystemForRegion(locale.country)
}

// CLDR unitPreferenceData lists these regions as defaulting to Fahrenheit; everywhere else is Celsius.
actual fun getSystemTemperatureUnit(): TemperatureUnit =
    when (Locale.getDefault().country.uppercase(Locale.getDefault())) {
        "US",
        "BS",
        "BZ",
        "KY",
        "PR",
        "PW",
        -> TemperatureUnit.FAHRENHEIT

        else -> TemperatureUnit.CELSIUS
    }

actual fun currentLocaleCode(): String = Locale.getDefault().language

actual fun currentRegionCode(): String = Locale.getDefault().country

actual fun currentLocaleQualifier(): String {
    val locale = Locale.getDefault()
    val country = locale.country
    return if (country.isNotEmpty()) "${locale.language}-r$country" else locale.language
}

actual fun String?.isValidAddress(): Boolean {
    val value = this?.trim()
    return when {
        value.isNullOrEmpty() -> false
        value == LOCALHOST -> true
        IPV4_PATTERN.matches(value) -> value.split('.').all { segment -> segment.toIntOrNull() in 0..MAX_IPV4_SEGMENT }
        value.contains(':') -> runCatching { InetAddress.getByName(value) }.isSuccess
        else -> DOMAIN_PATTERN.matches(value)
    }
}

private val IPV4_PATTERN = Regex("^(?:\\d{1,3}\\.){3}\\d{1,3}${'$'}")
private val DOMAIN_PATTERN = Regex("^(?=.{1,253}${'$'})(?:(?!-)[A-Za-z0-9-]{1,63}(?<!-)\\.)+[A-Za-z]{2,63}${'$'}")

private const val MINUTE_MILLIS = 60_000L
private const val HOUR_MILLIS = 3_600_000L
private const val DAY_MILLIS = 86_400_000L
private const val MAX_IPV4_SEGMENT = 255
private const val LOCALHOST = "localhost"
