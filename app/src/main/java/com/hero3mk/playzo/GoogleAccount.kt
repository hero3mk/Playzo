package com.hero3mk.playzo

/**
 * Google sign-in, and the one thing it is waiting for.
 *
 * The call that opens the Google sheet and hands back an id token goes here, and it needs the
 * project's Web client ID: Firebase creates that when the Google provider is enabled in the
 * console, and it arrives through firebase.properties as FB_WEB_CLIENT_ID. Until it is there,
 * [googleSignInReady] is false and the profile says so, rather than showing a button that fails.
 *
 * When the ID exists, the shape is:
 *   GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
 *       .requestIdToken(googleWebClientId()).requestEmail().build()
 *   -> GoogleSignIn.getClient(context, options).signInIntent
 *   -> GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java).idToken
 *   -> AccountStore.linkGoogle(idToken) for an anonymous account, or signInGoogle(idToken) for one
 *      that already exists. The outcome comes back through authOutcome(), which already covers the
 *      four paths he asked about.
 */
fun googleWebClientId(): String = BuildConfig.FB_WEB_CLIENT_ID.trim()

fun googleSignInReady(): Boolean = googleWebClientId().isNotEmpty()
