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
@file:Suppress("MagicNumber", "ReturnCount", "TooManyFunctions")

package org.meshtastic.core.model.pangea

/**
 * What a tap on a link in a received message may do (Pangea-Apple `MessageLinkPolicy.swift`). A message's link text can
 * say anything, so a web link is opened only after the user has seen the host it really goes to; phone numbers and
 * e-mail addresses go to apps that ask first; another app's scheme isn't opened at all, and is shown as plain text so
 * it doesn't look like a link.
 */
object MessageLinkPolicy {
    /** Where a tapped link goes. */
    sealed interface Action {
        /**
         * A web page. The user is shown [host], the one the link really opens, and asked first. [url] is the link
         * rebuilt around that host (and without any `user@` in front of it), so what opens is what was shown.
         */
        data class ConfirmWeb(val host: String, val url: String) : Action

        /** A phone number. The dialler opens with the number in it; nothing is called until the user calls. */
        data object Call : Action

        /** An e-mail address. Mail opens a draft, and nothing is sent until the user sends it. */
        data object Mail : Action

        /**
         * Anything else: another app's scheme, or a web link with no host or one that isn't a plain name once decoded.
         * Not opened.
         */
        data object Refuse : Action
    }

    private const val MAX_LENGTH = 2048
    private const val MAX_HOST = 253
    private const val MAX_LABEL = 63
    private const val MAX_PORT_DIGITS = 5
    private const val HOST_CHARACTERS = "abcdefghijklmnopqrstuvwxyz0123456789.-_"
    private const val PHONE_CHARACTERS = "0123456789+-.() "
    private const val MESHTASTIC_HOST = "meshtastic.org"

    fun action(url: String): Action {
        if (url.length > MAX_LENGTH) return Action.Refuse
        val colon = url.indexOf(':')
        if (colon <= 0) return Action.Refuse
        val rest = url.substring(colon + 1)
        return when (url.substring(0, colon).lowercase()) {
            "http" -> web("http", rest)

            "https" -> web("https", rest)

            "tel" ->
                if (rest.any { it in '0'..'9' } && rest.all { it in PHONE_CHARACTERS }) Action.Call else Action.Refuse

            "mailto" -> if (rest.isNotEmpty() && rest.none(::isControlOrSpace)) Action.Mail else Action.Refuse

            else -> Action.Refuse
        }
    }

    /**
     * Pangea's own links, which the message view hands to the app itself instead of asking [action]: invites and
     *
     * @codes (`pangea://…`), and Meshtastic contact and channel links.
     */
    fun isPangeaLink(url: String): Boolean {
        if (url.length > MAX_LENGTH) return false
        if (url.substringBefore(':', "").equals(PangeaCode.SCHEME, ignoreCase = true)) return true
        val web = action(url) as? Action.ConfirmWeb ?: return false
        if (web.host != MESHTASTIC_HOST && web.host != "www.$MESHTASTIC_HOST") return false
        val path = web.url.substringAfter("://").substringAfter('/', "").substringBefore('#').substringBefore('?')
        return path.split('/').any { it.equals("e", ignoreCase = true) || it.equals("v", ignoreCase = true) }
    }

    /** Whether a tap on this link in a message does anything. One that doesn't is shown as plain text. */
    fun opens(url: String): Boolean = isPangeaLink(url) || action(url) != Action.Refuse

    /**
     * [link], one of Pangea's own, as it is acted on when tapped inside a message off the mesh. A person's link keeps
     * only their code ([PangeaCode.codeOnlyLink]): anyone can post one with a friend's name and code and their own key.
     * Everything else is passed on as it is, and asks before it changes anything.
     */
    fun fromMessage(link: String): String {
        val isPerson =
            link.substringBefore(':', "").equals(PangeaCode.SCHEME, ignoreCase = true) &&
                GroupInvite.fromLink(link) == null
        return if (isPerson) PangeaCode.codeOnlyLink(link) ?: link else link
    }

    private fun isControlOrSpace(c: Char): Boolean = c.code <= 0x20 || c.code == 0x7F

    private fun web(scheme: String, afterColon: String): Action {
        // A browser drops tabs and line breaks from a link before reading it, so one that holds any isn't trusted.
        if (!afterColon.startsWith("//") || afterColon.any(::isControlOrSpace)) return Action.Refuse
        val body = afterColon.substring(2)
        val end = body.indexOfFirst { it == '/' || it == '?' || it == '#' }.let { if (it < 0) body.length else it }
        val authority = body.substring(0, end)
        // A browser reads "\" as "/" here, which would end the host early.
        if (authority.isEmpty() || '\\' in authority) return Action.Refuse
        val hostPort = authority.substringAfterLast('@')
        val rawHost: String
        val port: String
        val isIpv6 = hostPort.startsWith("[")
        if (isIpv6) {
            val close = hostPort.indexOf(']')
            if (close < 0) return Action.Refuse
            rawHost = hostPort.substring(1, close)
            val after = hostPort.substring(close + 1)
            port =
                when {
                    after.isEmpty() -> ""
                    after.startsWith(":") -> after.substring(1)
                    else -> return Action.Refuse
                }
        } else {
            val split = hostPort.lastIndexOf(':')
            rawHost = if (split < 0) hostPort else hostPort.substring(0, split)
            port = if (split < 0) "" else hostPort.substring(split + 1)
        }
        if (port.length > MAX_PORT_DIGITS || port.any { it !in '0'..'9' }) return Action.Refuse
        val host = (if (isIpv6) ipv6Host(rawHost) else nameHost(rawHost)) ?: return Action.Refuse
        val opened = buildString {
            append(scheme).append("://")
            if (isIpv6) append('[').append(host).append(']') else append(host)
            if (port.isNotEmpty()) append(':').append(port)
            append(body, end, body.length)
        }
        return Action.ConfirmWeb(host, opened)
    }

    /** An IPv6 address as written between its brackets. A zone ("%25en0") or anything else unusual is refused. */
    private fun ipv6Host(raw: String): String? {
        val host = raw.lowercase()
        val plain = host.isNotEmpty() && host.all { it in "0123456789abcdef:." } && ':' in host
        return host.takeIf { plain }
    }

    /**
     * The host as it will be looked up: percent-decoded, lowercased, without a trailing dot, and in ASCII. A name in
     * another script is shown in its `xn--` form, so a look-alike of a familiar name doesn't pass for it. Null when the
     * result isn't a plain name or an IP address.
     */
    private fun nameHost(raw: String): String? {
        val decoded = percentDecode(raw) ?: return null
        val scalars = CodePoints.codePoints(decoded.lowercase())
        val mapped = ArrayList<Int>(scalars.size)
        for (cp in scalars) {
            mapped +=
                when {
                    cp < 0x80 -> if (cp.toChar() in HOST_CHARACTERS) cp else return null

                    // The full stops of other scripts separate labels just as "." does.
                    cp == 0x3002 || cp == 0xFF0E || cp == 0xFF61 -> '.'.code

                    isNameScalar(cp) -> cp

                    else -> return null
                }
        }
        val labels = ArrayList<String>()
        for (label in CodePoints.fromCodePoints(mapped).split('.')) {
            labels += if (label.all { it.code < 0x80 }) label else "xn--" + (punycode(label) ?: return null)
        }
        var host = labels.joinToString(".")
        if (host.endsWith(".")) host = host.dropLast(1)
        val fits = host.isNotEmpty() && host.length <= MAX_HOST && host.split('.').all { it.length <= MAX_LABEL }
        return host.takeIf { fits }
    }

    /** Letters, digits and the marks that belong to them. Not symbols, spaces, or anything that draws nothing. */
    private fun isNameScalar(cp: Int): Boolean = when (UnicodeProps.category(cp)) {
        CharCategory.UPPERCASE_LETTER,
        CharCategory.LOWERCASE_LETTER,
        CharCategory.TITLECASE_LETTER,
        CharCategory.MODIFIER_LETTER,
        CharCategory.OTHER_LETTER,
        CharCategory.DECIMAL_DIGIT_NUMBER,
        CharCategory.NON_SPACING_MARK,
        CharCategory.COMBINING_SPACING_MARK,
        -> !UnicodeProps.isDefaultIgnorable(cp)

        else -> false
    }

    /** [text] with every `%XX` replaced by its byte, read as UTF-8. Null when it isn't valid. */
    private fun percentDecode(text: String): String? {
        if ('%' !in text) return text
        val bytes = ArrayList<Byte>(text.length)
        var index = 0
        while (index < text.length) {
            val c = text[index]
            if (c == '%') {
                if (index + 2 > text.length - 1) return null
                val high = text[index + 1].digitToIntOrNull(radix = 16) ?: return null
                val low = text[index + 2].digitToIntOrNull(radix = 16) ?: return null
                bytes += (high * 16 + low).toByte()
                index += 3
            } else {
                val count = CodePoints.charCountAt(text, index)
                text.substring(index, index + count).encodeToByteArray().forEach { bytes += it }
                index += count
            }
        }
        return runCatching { bytes.toByteArray().decodeToString(throwOnInvalidSequence = true) }.getOrNull()
    }

    // Punycode (RFC 3492), the encoding behind `xn--` names.
    private const val BASE = 36
    private const val T_MIN = 1
    private const val T_MAX = 26
    private const val SKEW = 38
    private const val DAMP = 700
    private const val INITIAL_BIAS = 72
    private const val INITIAL_N = 0x80

    internal fun punycode(label: String): String? {
        val input = CodePoints.codePoints(label)
        val out = StringBuilder()
        input.filter { it < INITIAL_N }.forEach { out.append(it.toChar()) }
        val basic = out.length
        var handled = basic
        if (basic > 0) out.append('-')
        var n = INITIAL_N
        var delta = 0L
        var bias = INITIAL_BIAS
        while (handled < input.size) {
            val next = input.filter { it >= n }.min()
            delta += (next - n).toLong() * (handled + 1)
            if (delta > Int.MAX_VALUE) return null
            n = next
            for (cp in input) {
                if (cp < n) delta++
                if (cp == n) {
                    appendVariableLength(out, delta.toInt(), bias)
                    bias = adapt(delta.toInt(), handled + 1, handled == basic)
                    delta = 0
                    handled++
                }
            }
            delta++
            n++
        }
        return out.toString()
    }

    /** One delta as a variable-length integer in base 36, least significant digit first. */
    private fun appendVariableLength(out: StringBuilder, delta: Int, bias: Int) {
        var q = delta
        var k = BASE
        while (true) {
            val t =
                when {
                    k <= bias -> T_MIN
                    k >= bias + T_MAX -> T_MAX
                    else -> k - bias
                }
            if (q < t) break
            out.append(punycodeDigit(t + (q - t) % (BASE - t)))
            q = (q - t) / (BASE - t)
            k += BASE
        }
        out.append(punycodeDigit(q))
    }

    private fun punycodeDigit(d: Int): Char = if (d < T_MAX) 'a' + d else '0' + (d - T_MAX)

    private fun adapt(delta: Int, points: Int, first: Boolean): Int {
        var d = if (first) delta / DAMP else delta / 2
        d += d / points
        var k = 0
        while (d > (BASE - T_MIN) * T_MAX / 2) {
            d /= BASE - T_MIN
            k += BASE
        }
        return k + BASE * d / (d + SKEW)
    }
}
