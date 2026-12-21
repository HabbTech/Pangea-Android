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

/** Pangea-Apple ProfileCardTrustTests and ProfileTests: who a group may name, the card limit, and names. */
class ProfileCardTrustTest {
    private val groupKey = "1:Trail:abcd"

    private fun accepts(
        cardCamePrivately: Boolean = false,
        savedContact: Boolean = false,
        privateChat: Boolean = false,
        memberEvidence: Boolean = true,
    ) = ProfileRules.acceptsGroupCard(cardCamePrivately, savedContact, privateChat, memberEvidence)

    @Test
    fun aMembersCardIsKept() {
        assertTrue(accepts())
    }

    @Test
    fun aGroupNeverSpeaksForSomeoneWhoseCardMustComeFromTheirKey() {
        assertFalse(accepts(cardCamePrivately = true))
        assertFalse(accepts(savedContact = true))
        assertFalse(accepts(privateChat = true))
    }

    @Test
    fun withoutAnySignOfMembershipACardIsNotKept() {
        assertFalse(accepts(memberEvidence = false))
    }

    @Test
    fun aCardSoonAfterMineWentToTheGroupAnswersIt() {
        val sent = 1_800_000_000_000L
        assertTrue(ProfileRules.answersMyCard(sent, sent))
        assertTrue(ProfileRules.answersMyCard(sent, sent + 60_000))
        assertTrue(ProfileRules.answersMyCard(sent, sent + ProfileRules.GROUP_CARD_BACK_WINDOW_MILLIS))
        // Once the window has passed, before I've sent one there, or when the clock reads earlier than the send.
        assertFalse(ProfileRules.answersMyCard(sent, sent + ProfileRules.GROUP_CARD_BACK_WINDOW_MILLIS + 1))
        assertFalse(ProfileRules.answersMyCard(null, sent))
        assertFalse(ProfileRules.answersMyCard(sent, sent - 1))
    }

    @Test
    fun aCardAlreadyKeptFromTheSameGroupKeepsThemAMember() {
        val fromGroup = ContactProfile(cardSource = CardSource.GROUP, lastGroupKey = groupKey)
        assertTrue(ProfileRules.keptCardInGroup(fromGroup, groupKey))
        assertFalse(ProfileRules.keptCardInGroup(fromGroup, "2:Other:ffff"))
        assertFalse(ProfileRules.keptCardInGroup(fromGroup, null))
        assertFalse(ProfileRules.keptCardInGroup(fromGroup.copy(cardSource = CardSource.DIRECT), groupKey))
        assertFalse(ProfileRules.keptCardInGroup(null, groupKey))
    }

    @Test
    fun onlyAMessageToTheWholeGroupThatTheyWroteCountsAsAPost() {
        assertTrue(ProfileRules.countsAsGroupPost(ProfileRules.BROADCAST, isReaction = false))
        assertFalse(ProfileRules.countsAsGroupPost(ProfileRules.BROADCAST, isReaction = true))
        assertFalse(ProfileRules.countsAsGroupPost(0x12345678L, isReaction = false))
    }

    // MARK: The limit

    private fun cardOnly(source: CardSource, at: Long?) = ContactProfile(cardSource = source, cardReceivedAt = at)

    @Test
    fun underTheLimitNothingGoes() {
        val contacts = (1L..5L).associateWith { cardOnly(CardSource.GROUP, it) }
        assertTrue(ProfileRules.cardOnlyOverflow(contacts, cap = 5).isEmpty())
    }

    @Test
    fun groupCardsGoBeforePrivateOnesAndOldestFirst() {
        val contacts =
            mapOf(
                1L to cardOnly(CardSource.DIRECT, 10),
                2L to cardOnly(CardSource.GROUP, 300),
                3L to cardOnly(CardSource.GROUP, 100),
                4L to cardOnly(CardSource.DIRECT, 5),
                5L to cardOnly(CardSource.GROUP, 200),
            )
        assertEquals(listOf(3L, 5L), ProfileRules.cardOnlyOverflow(contacts, cap = 3))
        // Private cards go only once no group card is left.
        assertEquals(listOf(3L, 5L, 2L, 4L), ProfileRules.cardOnlyOverflow(contacts, cap = 1))
    }

    @Test
    fun savedContactsAndNicknamesAlwaysStayAndDoNotCount() {
        val contacts =
            mapOf(
                1L to cardOnly(CardSource.GROUP, 1).copy(isContact = true),
                2L to cardOnly(CardSource.GROUP, 2).copy(nickname = "Sam"),
                3L to cardOnly(CardSource.GROUP, 3),
                4L to cardOnly(CardSource.GROUP, 4),
            )
        assertEquals(listOf(3L), ProfileRules.cardOnlyOverflow(contacts, cap = 1))
    }

    @Test
    fun theCardJustTakenCountsButIsNeverTheOneToGo() {
        val contacts = (1L..4L).associateWith { cardOnly(CardSource.GROUP, it) }
        assertEquals(listOf(2L), ProfileRules.cardOnlyOverflow(contacts, cap = 3, keeping = 1L))
        // Without that, it would have been the first to go: a card that isn't kept at all.
        assertEquals(listOf(1L), ProfileRules.cardOnlyOverflow(contacts, cap = 3))
    }

    @Test
    fun cardsThatArrivedTogetherGoByNumberSoTheSameOnesGoEveryTime() {
        val contacts = listOf(9L, 3L, 7L, 1L).associateWith { cardOnly(CardSource.GROUP, 50) }
        assertEquals(listOf(1L, 3L), ProfileRules.cardOnlyOverflow(contacts, cap = 2))
        // An undated card is the last of its kind to go.
        val withUndated = contacts + (2L to cardOnly(CardSource.GROUP, null))
        assertEquals(listOf(1L, 3L, 7L), ProfileRules.cardOnlyOverflow(withUndated, cap = 2))
    }

    // MARK: Names

    @Test
    fun theNicknameComesFirstThenTheNameTheyChose() {
        val card = ProfileCard(displayName = "Samantha Rivera", emoji = "", color = 0)
        assertEquals("Sam", ProfileRules.chosenName(ContactProfile(card = card, nickname = "Sam")))
        assertEquals("Samantha Rivera", ProfileRules.chosenName(ContactProfile(card = card)))
        assertNull(ProfileRules.chosenName(ContactProfile()))
    }

    @Test
    fun aNameWithNothingToSeeIsNoName() {
        val blank = "\u200B \u2060"
        assertNull(ProfileRules.chosenName(ContactProfile(nickname = blank)))
        assertNull(
            ProfileRules.chosenName(ContactProfile(card = ProfileCard(displayName = blank, emoji = "", color = 0))),
        )
        val card = ProfileCard(displayName = "Sam", emoji = "", color = 0)
        assertEquals("Sam", ProfileRules.chosenName(ContactProfile(card = card, nickname = blank)))
    }

    @Test
    fun onlyAnEditMadeInTheFieldIsSaved() {
        // Untouched: nothing to save, even when the store has changed underneath.
        assertNull(ProfileRules.nicknameEdit(typed = "", loaded = "", stored = null))
        assertNull(ProfileRules.nicknameEdit(typed = "Sam", loaded = "Sam", stored = "Sam"))
        assertNull(ProfileRules.nicknameEdit(typed = "Sam", loaded = "Sam", stored = "Sammy"))
        // An edit, trimmed.
        assertEquals("Sam", ProfileRules.nicknameEdit(typed = "  Sam \n", loaded = "", stored = null))
        assertEquals("", ProfileRules.nicknameEdit(typed = "", loaded = "Sam", stored = "Sam"))
        // Typed to what the store already has: nothing to write.
        assertNull(ProfileRules.nicknameEdit(typed = "Sammy", loaded = "Sam", stored = "Sammy"))
        // Spaces alone are no edit.
        assertNull(ProfileRules.nicknameEdit(typed = "   ", loaded = "", stored = null))
    }
}
