package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

object AppCheckStatus {
    @Volatile
    var summary: String = "uninitialized"
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures DebugAppCheckProviderFactory reads the secret immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            AppCheckStatus.summary = if (debugToken.isNullOrEmpty()) {
                "Debug (no token extra)"
            } else {
                "Debug (token configured)"
            }
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    AppCheckStatus.summary = "Release (reCAPTCHA active)"
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    AppCheckStatus.summary = "Release (reCAPTCHA site key blank)"
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                AppCheckStatus.summary = "Release (recaptcha_site_key missing)"
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        AppCheckStatus.summary = "Error: ${e.javaClass.simpleName}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

suspend fun verifyAppCheckTokenForInference(): Result<Unit> = suspendCancellableCoroutine { cont ->
    try {
        FirebaseAppCheck.getInstance().getAppCheckToken(false)
            .addOnSuccessListener { result ->
                val raw = result.token
                val parts = raw.split(".")
                if (parts.size < 3) {
                    val decoded = try {
                        String(
                            Base64.decode(raw, Base64.URL_SAFE or Base64.NO_WRAP),
                            Charsets.UTF_8
                        )
                    } catch (_: Exception) {
                        "invalid_placeholder_token"
                    }
                    if (cont.isActive) {
                        cont.resume(
                            Result.failure(
                                IllegalStateException(
                                    "Firebase App Check token is invalid (${AppCheckStatus.summary} | placeholder=$decoded)"
                                )
                            )
                        )
                    }
                } else {
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }
            }
            .addOnFailureListener { ex ->
                val causeMsg = ex.cause?.localizedMessage?.let { " -> $it" }.orEmpty()
                if (cont.isActive) {
                    cont.resume(
                        Result.failure(
                            IllegalStateException(
                                "App Check failed (${AppCheckStatus.summary} | ${ex.javaClass.simpleName}: ${ex.localizedMessage}$causeMsg)",
                                ex
                            )
                        )
                    )
                }
            }
    } catch (e: Exception) {
        if (cont.isActive) {
            cont.resume(
                Result.failure(
                    IllegalStateException(
                        "App Check error (${AppCheckStatus.summary} | ${e.javaClass.simpleName}: ${e.localizedMessage})",
                        e
                    )
                )
            )
        }
    }
}

suspend fun diagnoseAppCheckFailure(): String = suspendCancellableCoroutine { cont ->
    try {
        FirebaseAppCheck.getInstance().getAppCheckToken(false)
            .addOnSuccessListener { result ->
                val raw = result.token
                val detail = try {
                    val parts = raw.split(".")
                    if (parts.size < 3) {
                        val decoded = String(
                            Base64.decode(raw, Base64.URL_SAFE or Base64.NO_WRAP),
                            Charsets.UTF_8
                        )
                        "placeholder=$decoded"
                    } else {
                        val payloadJson = String(
                            Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP),
                            Charsets.UTF_8
                        )
                        val json = JSONObject(payloadJson)
                        val exp = json.optLong("exp", 0L)
                        val nowSec = System.currentTimeMillis() / 1000L
                        val aud = json.opt("aud")?.toString().orEmpty()
                        "jwt_ok(expDelta=${exp - nowSec}s, aud=$aud)"
                    }
                } catch (ex: Exception) {
                    "token_inspect_err=${ex.javaClass.simpleName}"
                }
                if (cont.isActive) cont.resume(detail)
            }
            .addOnFailureListener { ex ->
                val causeMsg = ex.cause?.localizedMessage?.let { " -> $it" }.orEmpty()
                if (cont.isActive) {
                    cont.resume("${ex.javaClass.simpleName}: ${ex.localizedMessage}$causeMsg")
                }
            }
    } catch (e: Exception) {
        if (cont.isActive) {
            cont.resume("${e.javaClass.simpleName}: ${e.localizedMessage}")
        }
    }
}
