package com.hero3mk.playzo

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException

/**
 * Google sign-in. The Web client ID below is created by Firebase when the Google provider is
 * enabled, and it arrives through firebase.properties as FB_WEB_CLIENT_ID; without it the app
 * says so instead of offering a button that cannot work.
 */
fun googleWebClientId(): String = BuildConfig.FB_WEB_CLIENT_ID.trim()

fun googleSignInReady(): Boolean = googleWebClientId().isNotEmpty()

/** The client that opens the Google sheet, or null when this build has no client ID. */
fun googleSignInClient(context: Context): GoogleSignInClient? {
    if (!googleSignInReady()) return null
    val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken(googleWebClientId())
        .requestEmail()
        .build()
    return GoogleSignIn.getClient(context, options)
}

/**
 * What the Google sheet came back with: an id token, or the outcome that explains why not. The
 * token is handed to AccountStore, which either links it to the anonymous account (same uid) or
 * signs in to the account it already belongs to.
 */
fun googleIdTokenFrom(data: Intent?): Pair<String?, AuthOutcome?> {
    if (data == null) return null to AuthOutcome.Cancelled
    return try {
        val account = GoogleSignIn.getSignedInAccountFromIntent(data)
            .getResult(ApiException::class.java)
        val token = account?.idToken
        if (token.isNullOrBlank()) null to AuthOutcome.Failed else token to null
    } catch (e: ApiException) {
        null to authOutcome(e.statusCode.toString())
    }
}
