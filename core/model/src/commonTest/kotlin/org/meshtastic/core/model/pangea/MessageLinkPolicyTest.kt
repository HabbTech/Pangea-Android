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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Vectors from Pangea-Apple UntrustedContentTests ("Links in received messages"). */
class MessageLinkPolicyTest {

    /** The host the dialog shows for a web link, after checking Open goes to that same host. */
    private fun shownHost(link: String): String? {
        val web = MessageLinkPolicy.action(link) as? MessageLinkPolicy.Action.ConfirmWeb ?: return null
        val opens = MessageLinkPolicy.action(web.url)
        assertIs<MessageLinkPolicy.Action.ConfirmWeb>(opens, "$link opens ${web.url}")
        assertEquals(web.host, opens.host, "$link opens ${web.url}")
        assertEquals(web.url, opens.url, "rebuilding ${web.url} changes it")
        return web.host
    }

    private fun opened(link: String): String? =
        (MessageLinkPolicy.action(link) as? MessageLinkPolicy.Action.ConfirmWeb)?.url

    @Test
    fun aWebLinkShowsWhereItReallyGoes() {
        assertEquals("evil.example", shownHost("https://evil.example/"))
        assertEquals("evil.example", shownHost("https://maps.apple.com@evil.example/login"))
        assertEquals("evil.example", shownHost("HTTPS://Evil.Example./a"))
        assertEquals("evil.example", shownHost("https://%65vil.example/"))
        assertEquals("apple.com.evil.com", shownHost("https://apple.com%E3%80%82evil.com/"))
        assertEquals("::1", shownHost("https://[::1]:8080/"))
        assertEquals("evil.example", shownHost("https://apple.com:pass@evil.example:8443/x"))
    }

    @Test
    fun whatOpensIsWhatWasShown() {
        // The name in front of the @ is dropped, and the rest of the link is kept.
        assertEquals("https://evil.example/login", opened("https://maps.apple.com@evil.example/login"))
        assertEquals("https://evil.example/a", opened("HTTPS://Evil.Example./a"))
        assertEquals("https://[::1]:8080/", opened("https://[::1]:8080/"))
        assertEquals("http://example.org", opened("http://example.org"))
        assertEquals("https://example.org:8443/a/b?c=d#e", opened("https://example.org:8443/a/b?c=d#e"))
        assertEquals("https://evil.example#@apple.com", opened("https://evil.example#@apple.com"))
    }

    @Test
    fun aLookAlikeHostIsShownSpelledOut() {
        // "аpple.com" with a Cyrillic "а", written out and percent-encoded.
        assertEquals("xn--pple-43d.com", shownHost("https://\u0430pple.com/"))
        assertEquals("xn--pple-43d.com", shownHost("https://%D0%B0pple.com/"))
        // A right-to-left name, percent-encoded.
        assertTrue(shownHost("https://%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9.com/")!!.startsWith("xn--"))
        // Open goes to the spelled-out host, with the rest of the link kept.
        assertEquals("https://xn--pple-43d.com/x?y=1#z", opened("https://%D0%B0pple.com/x?y=1#z"))
    }

    @Test
    fun punycodeMatchesTheStandardsExamples() {
        assertEquals("mnchen-3ya", MessageLinkPolicy.punycode("münchen"))
        assertEquals("bcher-kva", MessageLinkPolicy.punycode("bücher"))
        assertEquals("pple-43d", MessageLinkPolicy.punycode("\u0430pple"))
        // RFC 3492 section 7.1 (L): 3年B組金八先生, lowercased as a host would be.
        assertEquals("3b-ww4c5e180e575a65lsy2b", MessageLinkPolicy.punycode("3年b組金八先生"))
        // (A) Arabic (Egyptian).
        assertEquals(
            "egbpdaj6bu4bxfgehfvwxn",
            MessageLinkPolicy.punycode(
                "\u0644\u064A\u0647\u0645\u0627\u0628\u062A\u0643\u0644\u0645\u0648\u0634\u0639\u0631\u0628\u064A\u061F",
            ),
        )
    }

    @Test
    fun aHostThatIsNotANameIsRefused() {
        // A slash, an @, a colon, a space or a control character hidden in the host, a direction override, bytes that
        // aren't text, and an address with a zone.
        val links =
            listOf(
                "https://evil.com%2Fapple.com/",
                "https://a%40b.com/",
                "https://apple.com%3A443/",
                "https://%20apple.com/",
                "https://ex%00ample.com/",
                "https://%E2%80%AEmoc.live/",
                "https://%FF.com/",
                "https://[fe80::1%25en0]/",
                "https://ex%ample.com/",
                "https://example.com%",
                "https://evil.com\\@apple.com/",
                "https://exa mple.com/",
                "https://exa\tmple.com/",
                "https://example.com:port/",
                "https://example.com:123456/",
                "https://[::1/",
                "https://[::1]x/",
                "https://%E2%80%8Bapple.com/",
                "https://apple\u2764.com/",
            )
        for (link in links) {
            assertEquals(MessageLinkPolicy.Action.Refuse, MessageLinkPolicy.action(link), link)
            assertFalse(MessageLinkPolicy.opens(link), link)
        }
    }

    @Test
    fun otherSchemesAreNotOpened() {
        val links =
            listOf(
                "foo://bar",
                "javascript:alert(1)",
                "ssh://host",
                "file:///etc/hosts",
                "sms:+15550100",
                "https://",
                "http:///path",
                "https:evil.example",
                "https:/evil.example",
                "intent://scan/#Intent;scheme=zxing;end",
                "content://settings/secure",
                "market://details?id=x",
                "tel:*%2306%23",
                "tel:",
                "mailto:",
                "no scheme at all",
                ":",
            )
        for (link in links) assertEquals(MessageLinkPolicy.Action.Refuse, MessageLinkPolicy.action(link), link)
    }

    @Test
    fun ordinaryLinksStillWork() {
        assertEquals("meshtastic.org", shownHost("https://meshtastic.org/docs"))
        assertEquals("www.example.com", shownHost("https://www.example.com"))
        assertEquals("192.168.1.10", shownHost("http://192.168.1.10:8080/"))
        assertEquals(MessageLinkPolicy.Action.Call, MessageLinkPolicy.action("tel:415-555-0100"))
        assertEquals(MessageLinkPolicy.Action.Call, MessageLinkPolicy.action("tel:+1 (415) 555 0100"))
        assertEquals(MessageLinkPolicy.Action.Mail, MessageLinkPolicy.action("mailto:bob@example.com"))
    }

    @Test
    fun onlyLinksThatOpenLookLikeLinks() {
        val open =
            listOf(
                "pangea://dm?code=abc",
                "pangea://group#abc",
                "https://meshtastic.org/e/#CgUYAyIBAQ",
                "https://www.meshtastic.org/v/#abc",
                "https://example.org/",
                "tel:4155550100",
                "mailto:bob@example.com",
            )
        for (link in open) assertTrue(MessageLinkPolicy.opens(link), link)
        val closed =
            listOf(
                "sms:+15550100",
                "foo://bar",
                "meshtastic://meshtastic/settings/security",
                "meshtastic:///map",
                "https://evil.com%2Fapple.com/",
            )
        for (link in closed) assertFalse(MessageLinkPolicy.opens(link), link)
    }

    @Test
    fun onlyTheRealMeshtasticHostCountsAsOneOfOurLinks() {
        assertTrue(MessageLinkPolicy.isPangeaLink("https://meshtastic.org/e/#CgUYAyIBAQ"))
        assertTrue(MessageLinkPolicy.isPangeaLink("https://MESHTASTIC.org/V/#abc"))
        assertFalse(MessageLinkPolicy.isPangeaLink("https://meshtastic.org/docs"))
        assertFalse(MessageLinkPolicy.isPangeaLink("https://meshtastic.org@evil.example/e/#x"))
        assertFalse(MessageLinkPolicy.isPangeaLink("https://meshtastic.org.evil.example/e/#x"))
        assertFalse(MessageLinkPolicy.isPangeaLink("https://evil.example/e/#x"))
    }

    @Test
    fun aPersonsLinkTappedInAMessageKeepsOnlyTheirCode() {
        val code = PangeaCode.code(0x1A2B3C4DL).filter { it != '@' && it != '-' }
        val fromMessage = MessageLinkPolicy.fromMessage("pangea://dm/$code#AAAA")
        assertEquals("pangea://dm/$code", fromMessage)
        assertNull(PangeaCode.invite(fromMessage)?.contact)
        // A group invite and a Meshtastic link are passed on as they are.
        assertEquals("pangea://group#abc", MessageLinkPolicy.fromMessage("pangea://group#abc"))
        assertEquals("https://meshtastic.org/v/#abc", MessageLinkPolicy.fromMessage("https://meshtastic.org/v/#abc"))
    }

    @Test
    fun hugeLinksAreRefused() {
        assertEquals(
            MessageLinkPolicy.Action.Refuse,
            MessageLinkPolicy.action("https://example.org/" + "a".repeat(3000)),
        )
        assertEquals(MessageLinkPolicy.Action.Refuse, MessageLinkPolicy.action("https://" + "a".repeat(64) + ".com/"))
    }
}
