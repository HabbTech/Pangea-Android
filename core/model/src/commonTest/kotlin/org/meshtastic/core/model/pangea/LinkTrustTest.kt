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

import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.common.util.CommonUri
import org.meshtastic.core.model.util.getSharedContactUrl
import org.meshtastic.core.model.util.toSharedContact
import org.meshtastic.core.model.util.withoutLinkTrustFlags
import org.meshtastic.proto.SharedContact
import org.meshtastic.proto.User
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What a link may and may not decide, as Pangea-Apple LinkTrustTests.swift checks it. */
class LinkTrustTest {
    private val linkKey: ByteString = ByteArray(32) { 0x2B }.toByteString()
    private val nodeNum = 0x1A2B3C4DL

    /** A contact as a hostile link would carry it: marked checked in person, and marked to be ignored. */
    private fun forgedContact(name: String = "Alice", key: ByteString = linkKey): SharedContact =
        SharedContact.Builder()
            .also {
                it.node_num = nodeNum.toInt()
                it.user =
                    User.Builder()
                        .also { user ->
                            user.long_name = name
                            user.short_name = "AL"
                            user.public_key = key
                        }
                        .build()
                it.manually_verified = true
                it.should_ignore = true
            }
            .build()

    private fun pangeaLink(contact: SharedContact): String {
        val data = SharedContact.ADAPTER.encode(contact).toByteString().base64Url().trimEnd('=')
        val raw = PangeaCode.code(nodeNum).filter { it != '@' && it != '-' }
        return "pangea://dm/$raw#$data"
    }

    @Test
    fun strippingDropsTheTrustAndIgnoreBitsAndKeepsWhoTheyAre() {
        val forged = forgedContact()
        val stripped = forged.withoutLinkTrustFlags
        assertFalse(stripped.manually_verified)
        assertFalse(stripped.should_ignore)
        assertEquals(forged.node_num, stripped.node_num)
        assertEquals(forged.user, stripped.user)
    }

    @Test
    fun aPangeaLinkCannotCarryTheTrustOrIgnoreBits() {
        val invite = assertNotNull(PangeaCode.invite(pangeaLink(forgedContact())))
        val contact = assertNotNull(invite.contact)
        assertFalse(contact.manually_verified)
        assertFalse(contact.should_ignore)
        assertEquals(linkKey, contact.user?.public_key)
        assertEquals("Alice", invite.displayName)
    }

    @Test
    fun aMeshtasticContactLinkCannotCarryThemEither() {
        val link = forgedContact().getSharedContactUrl().toString()
        val invite = assertNotNull(PangeaCode.invite(link))
        val contact = assertNotNull(invite.contact)
        assertFalse(contact.manually_verified)
        assertFalse(contact.should_ignore)
        assertEquals(linkKey, contact.user?.public_key)

        // The import dialog's own decoder drops them as well.
        val imported = CommonUri.parse(link).toSharedContact()
        assertFalse(imported.manually_verified)
        assertFalse(imported.should_ignore)
        assertEquals(linkKey, imported.user?.public_key)
    }

    @Test
    fun theContactForTheRadioIsStrippedAndNeedsAKey() {
        val handed = PangeaCode.Invite(nodeNum, forgedContact())
        val contact = assertNotNull(handed.linkContact)
        assertFalse(contact.manually_verified)
        assertFalse(contact.should_ignore)
        assertEquals(linkKey, contact.user?.public_key)

        val keyless = PangeaCode.Invite(nodeNum, forgedContact(key = ByteString.EMPTY))
        assertNull(keyless.linkContact)
        assertNull(PangeaCode.Invite(nodeNum).linkContact)
    }

    @Test
    fun onlyACodeReadByTheCameraCountsAsScannedInPerson() {
        val link = pangeaLink(forgedContact())
        val scanned = assertNotNull(PangeaCode.scannedInvite(link))
        assertTrue(scanned.scannedInPerson)
        assertEquals(linkKey, scanned.linkContact?.public_key())
        // The same link typed or pasted is not a scan.
        assertFalse(assertNotNull(PangeaCode.invite(link)).scannedInPerson)
        assertNull(PangeaCode.scannedInvite("not a code"))
    }

    @Test
    fun aLinkTappedInAMessageKeepsOnlyTheCode() {
        val link = pangeaLink(forgedContact())
        val codeOnly = assertNotNull(PangeaCode.codeOnlyLink(link))
        assertFalse('#' in codeOnly)
        val invite = assertNotNull(PangeaCode.invite(codeOnly))
        assertEquals(nodeNum, invite.nodeNum)
        assertNull(invite.contact)
        assertNull(invite.displayName)

        val typed = assertNotNull(PangeaCode.Invite(nodeNum, forgedContact()).codeOnly)
        assertNull(typed.contact)
        assertEquals(nodeNum, typed.nodeNum)

        // A group invite or anything else isn't a person's link.
        assertNull(PangeaCode.codeOnlyLink("pangea://group#abc"))
        assertNull(PangeaCode.codeOnlyLink("https://example.com/"))
    }

    @Test
    fun aLinksKeyNeedsAYesAndATypedCodeDoesNot() {
        val fromLink = assertNotNull(PangeaCode.invite(pangeaLink(forgedContact())))
        assertTrue(PangeaCode.needsLinkConfirmation(fromLink, connected = true, myNodeNum = 99L, holdsKey = false))

        val typed = assertNotNull(PangeaCode.invite(PangeaCode.code(nodeNum)))
        assertNull(typed.contact)
        assertFalse(PangeaCode.needsLinkConfirmation(typed, connected = true, myNodeNum = 99L, holdsKey = false))
    }

    @Test
    fun noQuestionWhenStartingWouldStopEarlyAnyway() {
        val fromLink = assertNotNull(PangeaCode.invite(pangeaLink(forgedContact())))
        // No radio, their own code, or a link with no key in it.
        assertFalse(PangeaCode.needsLinkConfirmation(fromLink, connected = false, myNodeNum = 99L, holdsKey = false))
        assertFalse(PangeaCode.needsLinkConfirmation(fromLink, connected = true, myNodeNum = null, holdsKey = false))
        assertFalse(PangeaCode.needsLinkConfirmation(fromLink, connected = true, myNodeNum = nodeNum, holdsKey = false))
        val keyless = PangeaCode.Invite(nodeNum, forgedContact(key = ByteString.EMPTY))
        assertFalse(PangeaCode.needsLinkConfirmation(keyless, connected = true, myNodeNum = 99L, holdsKey = false))
    }

    @Test
    fun aKeyWeAlreadyHoldWinsWithNoQuestion() {
        val fromLink = assertNotNull(PangeaCode.invite(pangeaLink(forgedContact())))
        assertFalse(PangeaCode.needsLinkConfirmation(fromLink, connected = true, myNodeNum = 99L, holdsKey = true))
    }

    @Test
    fun withoutAYesNothingFromTheLinkIsWrittenToTheRadio() {
        val fromLink = assertNotNull(PangeaCode.invite(pangeaLink(forgedContact())))
        assertNull(PangeaCode.contactForRadio(fromLink, userSaidAdd = false))
    }

    @Test
    fun afterAYesTheKeyGoesToTheRadioWithoutTheTrustOrIgnoreBits() {
        val fromLink = assertNotNull(PangeaCode.invite(pangeaLink(forgedContact())))
        val contact = assertNotNull(PangeaCode.contactForRadio(fromLink, userSaidAdd = true))
        assertEquals(nodeNum.toInt(), contact.node_num)
        assertEquals(linkKey, contact.user?.public_key)
        assertFalse(contact.manually_verified)
        assertFalse(contact.should_ignore)
    }

    @Test
    fun aQrCodeScannedInPersonAddsTheirKeyWithNoQuestion() {
        val scanned = assertNotNull(PangeaCode.scannedInvite(pangeaLink(forgedContact())))
        assertFalse(PangeaCode.needsLinkConfirmation(scanned, connected = true, myNodeNum = 99L, holdsKey = false))
        val contact = assertNotNull(PangeaCode.contactForRadio(scanned, userSaidAdd = false))
        assertEquals(linkKey, contact.user?.public_key)
        assertFalse(contact.manually_verified)
        assertFalse(contact.should_ignore)
    }

    @Test
    fun aLinkTappedInAMessageAsksForNothingAndWritesNothing() {
        val codeOnly = assertNotNull(PangeaCode.codeOnlyLink(pangeaLink(forgedContact())))
        val invite = assertNotNull(PangeaCode.invite(codeOnly))
        assertFalse(PangeaCode.needsLinkConfirmation(invite, connected = true, myNodeNum = 99L, holdsKey = false))
        assertNull(PangeaCode.contactForRadio(invite, userSaidAdd = true))
    }

    private fun SharedContact.public_key(): ByteString? = user?.public_key
}
