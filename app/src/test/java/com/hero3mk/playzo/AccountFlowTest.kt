package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Linking must keep the uid. These tests are what stop a future change quietly turning a link into
 * a switch, which is exactly how someone would lose their progress without noticing.
 */
class AccountFlowTest {

    @Test
    fun aLinkKeepsTheUid() {
        assertEquals(
            AccountTransition.LinkedInPlace,
            accountTransition("anon-uid", "anon-uid", linked = true)
        )
        assertEquals(AccountState.Linked, accountStateAfter(AccountTransition.LinkedInPlace, AuthOutcome.Linked))
    }

    @Test
    fun aDifferentUidIsASwitchAndTheLocalCacheIsWiped() {
        val t = accountTransition("anon-uid", "other-uid", linked = false)
        assertEquals(AccountTransition.Switched, t)
        assertTrue(mustWipeLocal("anon-uid", "other-uid"))
    }

    @Test
    fun theSameAccountNeverWipesTheCache() {
        assertFalse(mustWipeLocal("anon-uid", "anon-uid"))
        assertFalse(mustWipeLocal(null, "anon-uid"))
    }

    @Test
    fun aNewPhoneSigningInSwitchesAndRestoresThatAccount() {
        // A phone always has its own anonymous uid before anyone signs in, so signing in to another
        // account is a switch: the cache on this phone belongs to the guest, and it must be wiped
        // before the account's own data is shown.
        val t = accountTransition("fresh-uid", "real-uid", linked = false)
        assertEquals(AccountTransition.Switched, t)
        assertTrue(mustWipeLocal("fresh-uid", "real-uid"))
        assertEquals(AccountState.Linked, accountStateAfter(t, AuthOutcome.SignedIn))
    }

    @Test
    fun aPhoneWithNoUserAtAllIsARestore() {
        assertEquals(AccountTransition.Restored, accountTransition(null, "real-uid", linked = false))
        assertEquals(AccountState.Linked, accountStateAfter(AccountTransition.Restored, AuthOutcome.SignedIn))
    }

    @Test
    fun signingOutLeavesAGuest() {
        assertEquals(AccountTransition.SignedOut, accountTransition("anon-uid", null, linked = false))
        assertEquals(AccountState.Guest, accountStateAfter(AccountTransition.SignedOut, AuthOutcome.Cancelled))
    }

    @Test
    fun aCancelledAttemptDoesNotMakeTheAccountLinked() {
        assertEquals(AccountState.Guest, accountStateAfter(AccountTransition.LinkedInPlace, AuthOutcome.Cancelled))
        assertEquals(AccountState.Guest, accountStateAfter(AccountTransition.Switched, AuthOutcome.Failed))
    }
}
