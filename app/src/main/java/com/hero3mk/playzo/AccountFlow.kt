package com.hero3mk.playzo

/**
 * The account transitions, kept out of the view model so they can be argued about and tested.
 *
 * The one rule everything rests on: linking Google upgrades the anonymous user in place, so the
 * uid does not change. If a "link" ever comes back with a different uid, it was not a link, and
 * the app must not pretend the progress came with it.
 */
enum class AccountTransition {
    /** Same uid before and after: the data is where it was, nothing to copy. */
    LinkedInPlace,

    /** A different uid: this is a switch to another account, and local data must not follow it. */
    Switched,

    /** Signed in on a phone that had nothing: the account's own data is what shows. */
    Restored,

    /** Back to a guest: a fresh anonymous user with no data. */
    SignedOut
}

/** What to do with the cache on this phone when the account changes. */
fun mustWipeLocal(lastUid: String?, nextUid: String?): Boolean {
    if (lastUid.isNullOrBlank()) return false
    return lastUid != nextUid
}

/**
 * The transition a finished link or sign-in amounts to, from the uids alone. [linked] is true when
 * the call was linkWithCredential rather than signInWithCredential.
 */
fun accountTransition(before: String?, after: String?, linked: Boolean): AccountTransition = when {
    before.isNullOrBlank() && after.isNullOrBlank() -> AccountTransition.SignedOut
    before.isNullOrBlank() -> AccountTransition.Restored
    before == after && linked -> AccountTransition.LinkedInPlace
    before == after -> AccountTransition.Restored
    else -> AccountTransition.Switched
}

/** The state the profile screen shows once a transition has landed. */
fun accountStateAfter(t: AccountTransition, outcome: AuthOutcome): AccountState = when {
    outcome == AuthOutcome.Cancelled || outcome == AuthOutcome.Failed -> AccountState.Guest
    t == AccountTransition.LinkedInPlace || t == AccountTransition.Restored -> AccountState.Linked
    t == AccountTransition.Switched -> AccountState.Linked
    else -> AccountState.Guest
}
