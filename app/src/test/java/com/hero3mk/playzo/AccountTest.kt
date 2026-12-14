package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The four error paths he asked about, plus the two that would otherwise be silent: a provider
 * that is not enabled, and a code nobody has seen before.
 */
class AccountTest {

    @Test
    fun anAccountAlreadyOnGoogleIsNotLinkedTwice() {
        val o = authOutcome("ERROR_PROVIDER_ALREADY_LINKED")
        assertEquals(AuthOutcome.AlreadyLinked, o)
        assertEquals(AuthStep.None, authStep(o))
    }

    @Test
    fun aGoogleAccountBelongingToSomeoneElseSendsYouToSignIn() {
        val o = authOutcome("ERROR_CREDENTIAL_ALREADY_IN_USE")
        assertEquals(AuthOutcome.InUse, o)
        assertEquals(AuthStep.SignInToExisting, authStep(o))
        val en = authMessage(o, ar = false)
        assertTrue("the message must say the progress does not move", en.contains("does not move"))
        assertTrue(authMessage(o, ar = true).contains("مش هينتقل"))
    }

    @Test
    fun cancellingIsNotAFailure() {
        assertEquals(AuthOutcome.Cancelled, authOutcome("ERROR_WEB_CONTEXT_CANCELED"))
        assertEquals(AuthOutcome.Cancelled, authOutcome("12501"))
        assertEquals(AuthStep.None, authStep(AuthOutcome.Cancelled))
    }

    @Test
    fun aDroppedConnectionIsRetryable() {
        val o = authOutcome("ERROR_NETWORK_REQUEST_FAILED")
        assertEquals(AuthOutcome.Offline, o)
        assertEquals(AuthStep.Retry, authStep(o))
    }

    @Test
    fun aProviderThatIsNotEnabledSaysSo() {
        val o = authOutcome("ERROR_OPERATION_NOT_ALLOWED")
        assertEquals(AuthOutcome.NotEnabled, o)
        assertEquals(AuthStep.Explain, authStep(o))
        assertTrue(authMessage(o, ar = false).contains("not enabled"))
    }

    @Test
    fun anUnknownCodeIsHonestAboutNotKnowing() {
        assertEquals(AuthOutcome.Failed, authOutcome("ERROR_SOMETHING_NEW"))
        assertEquals(AuthOutcome.Failed, authOutcome(null))
        assertTrue(authMessage(AuthOutcome.Failed, ar = false).contains("Try again"))
    }

    @Test
    fun everyOutcomeHasAMessageInBothLanguages() {
        AuthOutcome.values().forEach { o ->
            assertTrue("no English message for $o", authMessage(o, ar = false).isNotBlank())
            assertTrue("no Arabic message for $o", authMessage(o, ar = true).isNotBlank())
        }
    }

    @Test
    fun theLocalCacheBelongsToOneAccount() {
        assertNotEquals(localCacheKey("uid-a"), localCacheKey("uid-b"))
        assertEquals("playzo_profile_guest", localCacheKey(""))
        assertTrue(localCacheKey("uid-a").endsWith("uid-a"))
    }

    @Test
    fun theAccountRowOnlyOffersGoogleWhenThisBuildCanDoIt() {
        assertEquals(AccountRow.GuestNoGoogle, accountRow(AccountState.Guest, googleReady = false))
        assertEquals(AccountRow.GuestReady, accountRow(AccountState.Guest, googleReady = true))
        assertEquals(AccountRow.Linked, accountRow(AccountState.Linked, googleReady = false))
        assertTrue(accountRowText(AccountRow.GuestNoGoogle, "", ar = false).contains("not set up"))
        assertTrue(accountRowText(AccountRow.Linked, "a@b.c", ar = false).contains("a@b.c"))
        assertTrue(accountRowText(AccountRow.GuestReady, "", ar = true).contains("جوجل"))
    }

    @Test
    fun signingOutSaysWhatItDoesAndThatItIsReversible() {
        val en = signOutConfirm(ar = false)
        assertTrue("the confirmation must say the progress stays", en.contains("stays on that account"))
        assertTrue("and that signing back in returns to it", en.contains("same Google account returns you"))
        val after = signOutDone(ar = false)
        assertTrue("the guest state must not be presented as the account", after.contains("not your Google account"))
        assertTrue(signOutDone(ar = true).contains("ضيف"))
        assertTrue(signOutConfirm(ar = true).contains("جوجل"))
    }

    @Test
    fun signingBackInWithTheSameAccountLandsOnTheSameData() {
        // The promise in the confirmation copy, as a rule: same uid, so the same nodes and the
        // same numbers, whichever way the session came back.
        assertEquals(AccountTransition.Restored, accountTransition("uid-one", "uid-one", linked = false))
        assertEquals(AccountState.Linked, accountStateAfter(AccountTransition.Restored, AuthOutcome.SignedIn))
        assertFalse(mustWipeLocal("uid-one", "uid-one"))
    }
}
