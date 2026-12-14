package com.hero3mk.playzo

/**
 * How the account stands. A guest is a Firebase anonymous user: real data, but it only lives as
 * long as this phone's app data. Linked means that same user now also carries Google, and the uid
 * did not change when it happened, which is why nothing has to be migrated.
 */
enum class AccountState { Guest, Linked, Busy }

/** What a link or sign-in attempt ended in, in the terms the app has to explain. */
enum class AuthOutcome {
    /** The anonymous user was upgraded in place: same uid, same data. */
    Linked,

    /** Signed in to an account that already existed on another phone. */
    SignedIn,

    /** This account already has Google attached. Nothing to do. */
    AlreadyLinked,

    /** The Google account is already a Playzo account with a different uid. */
    InUse,

    /** He closed the Google sheet, or the console cancelled it. */
    Cancelled,

    /** No usable connection. */
    Offline,

    /** Google sign-in is not enabled for the project, or the app is not configured for it. */
    NotEnabled,

    /** Anything else. The message says so rather than pretending to know. */
    Failed
}

/** What the app should do next, which is a decision and not a message. */
enum class AuthStep {
    /** Nothing: the account is where it should be. */
    None,

    /** The Google account exists under another uid, so sign in to it and say the guest data stays. */
    SignInToExisting,

    /** Try again when there is a connection. */
    Retry,

    /** Tell the person this build or the project is not set up for it yet. */
    Explain
}

/** Firebase and Play Services error codes, mapped once so every caller says the same thing. */
fun authOutcome(code: String?): AuthOutcome = when (code) {
    null, "" -> AuthOutcome.Failed
    "ERROR_PROVIDER_ALREADY_LINKED" -> AuthOutcome.AlreadyLinked
    "ERROR_CREDENTIAL_ALREADY_IN_USE" -> AuthOutcome.InUse
    "ERROR_EMAIL_ALREADY_IN_USE" -> AuthOutcome.InUse
    "ERROR_NETWORK_REQUEST_FAILED", "ERROR_NETWORK_ERROR" -> AuthOutcome.Offline
    "ERROR_WEB_CONTEXT_CANCELED", "ERROR_CANCELLED", "12501", "16" -> AuthOutcome.Cancelled
    "ERROR_OPERATION_NOT_ALLOWED", "ERROR_PROVIDER_NOT_ENABLED", "10" -> AuthOutcome.NotEnabled
    else -> AuthOutcome.Failed
}

/** The step that follows an outcome. Only one of these actually moves the account. */
fun authStep(outcome: AuthOutcome): AuthStep = when (outcome) {
    AuthOutcome.Linked, AuthOutcome.SignedIn, AuthOutcome.AlreadyLinked -> AuthStep.None
    AuthOutcome.InUse -> AuthStep.SignInToExisting
    AuthOutcome.Cancelled -> AuthStep.None
    AuthOutcome.Offline -> AuthStep.Retry
    AuthOutcome.NotEnabled, AuthOutcome.Failed -> AuthStep.Explain
}

/** What to tell him, in his language. Never claims a success it does not have. */
fun authMessage(outcome: AuthOutcome, ar: Boolean): String = when (outcome) {
    AuthOutcome.Linked ->
        if (ar) "اتربط حساب جوجل بحسابك، وتقدمك كله زي ما هو." else "Google is linked to your account. Your progress is unchanged."
    AuthOutcome.SignedIn ->
        if (ar) "دخلت بحسابك، وتقدمك رجع من السيرفر." else "Signed in. Your progress came back from the server."
    AuthOutcome.AlreadyLinked ->
        if (ar) "الحساب ده مربوط بجوجل خلاص." else "This account is already linked to Google."
    AuthOutcome.InUse ->
        if (ar) "حساب جوجل ده مربوط بحساب بلايزو تاني. دخول بيه هيفتح الحساب القديم، وتقدمك على التليفون ده مش هينتقل."
        else "That Google account already belongs to another Playzo account. Signing in opens the old one; this phone's progress does not move."
    AuthOutcome.Cancelled ->
        if (ar) "مكملتش الدخول بجوجل." else "Google sign-in was not finished."
    AuthOutcome.Offline ->
        if (ar) "مفيش نت كفاية. جرب تاني." else "No usable connection. Try again."
    AuthOutcome.NotEnabled ->
        if (ar) "الدخول بجوجل لسه مش مفعّل للمشروع." else "Google sign-in is not enabled for the project yet."
    AuthOutcome.Failed ->
        if (ar) "حصلت مشكلة مش معروفة في الدخول. جرب تاني." else "Something went wrong signing in. Try again."
}

/** What the profile's account row can honestly say right now. */
enum class AccountRow { GuestNoGoogle, GuestReady, Linked }

/**
 * Which row to show. Google is only offered when this build actually carries a Web client ID,
 * which only exists once the provider is enabled on the project.
 */
fun accountRow(state: AccountState, googleReady: Boolean): AccountRow = when {
    state == AccountState.Linked -> AccountRow.Linked
    googleReady -> AccountRow.GuestReady
    else -> AccountRow.GuestNoGoogle
}

fun accountRowText(row: AccountRow, email: String, ar: Boolean): String = when (row) {
    AccountRow.Linked ->
        if (ar) "متصل بجوجل: " + email else "Google: " + email
    AccountRow.GuestReady ->
        if (ar) "حسابك على التليفون ده بس. اربطه بجوجل عشان تفضل معاك."
        else "This account lives on this phone only. Link Google to keep it."
    AccountRow.GuestNoGoogle ->
        if (ar) "الدخول بجوجل لسه مش متظبط في النسخة دي."
        else "Google sign-in is not set up in this build yet."
}

/**
 * What the confirmation says before anything happens. It has to be true: the progress is on the
 * server under the same uid, so signing back in with the same Google account returns to it.
 */
fun signOutConfirm(ar: Boolean): String = if (ar)
    "هتخرج من حساب جوجل على التليفون ده. تقدمك محفوظ على حسابك، ولو دخلت تاني بنفس حساب جوجل هترجع لنفس الحساب بنفس الخبرة والانتصارات. التليفون هيفضل شغال كضيف من غير بياناتك."
else
    "You will sign out of the Google account on this phone. Your progress stays on that account: signing back in with the same Google account returns you to the same account with the same XP and wins. The phone carries on as a guest, without your data."

/** What the account row says once the sign-out has happened. */
fun signOutDone(ar: Boolean): String = if (ar)
    "خرجت من الحساب. إنت دلوقتي ضيف على التليفون ده: ده مش حساب جوجل ومفيهوش تقدمك. دخل تاني بنفس حساب جوجل وهترجع زي ما كنت."
else
    "Signed out. You are a guest on this phone now: that is not your Google account and it does not hold your progress. Sign in again with the same Google account and everything comes back."

/**
 * The local cache belongs to one account. Keying it by uid is what stops a signed-out phone
 * showing the previous player's level, history and name to the next person.
 */
fun localCacheKey(uid: String): String = "playzo_profile_" + uid.ifBlank { "guest" }
