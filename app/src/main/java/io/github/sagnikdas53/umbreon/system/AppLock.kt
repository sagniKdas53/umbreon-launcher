package io.github.sagnikdas53.umbreon.system

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The optional lock in front of hidden apps.
 *
 * Unlocking asks the system to confirm it is the phone's owner, with the fingerprint, face or
 * screen-lock PIN they already set up. Umbreon only learns yes or no: it never sees biometric data
 * and stores nothing. Android's own prompt is used rather than the androidx biometric library, so
 * the lock adds no dependency.
 *
 * An unlock lasts until the launcher leaves the screen (an app opens, or the screen turns off),
 * and lives only in memory.
 */
object AppLock {

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    /** The lock needs a screen lock behind it; without one there is nothing to confirm against. */
    fun isAvailable(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    fun relock() {
        _unlocked.value = false
    }

    /**
     * Asks the owner to confirm, then calls [onResult] on the main thread. Success also unlocks
     * hidden apps until [relock].
     */
    fun authenticate(context: Context, title: String, onResult: (Boolean) -> Unit = {}) {
        val done: (Boolean) -> Unit = { ok ->
            if (ok) _unlocked.value = true
            onResult(ok)
        }
        val activity = context.findActivity() ?: return done(false)
        // With no screen lock there is nothing to confirm against, and anyone holding the phone
        // already has it all; refusing would only trap the person (say, after a restore or after
        // removing their screen lock) with a lock they cannot turn off.
        if (!isAvailable(activity)) return done(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) prompt(activity, title, done)
        else confirmCredential(activity, title, done)
    }

    /** Android 10 and later: fingerprint or face, with the screen-lock PIN as the fallback. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun prompt(activity: ComponentActivity, title: String, done: (Boolean) -> Unit) {
        val builder = BiometricPrompt.Builder(activity).setTitle(title)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = done(true)
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) = done(false)
            // A single failed fingerprint is not final: the prompt stays up for another try.
        }
        runCatching {
            builder.build().authenticate(CancellationSignal(), activity.mainExecutor, callback)
        }.onFailure { done(false) }
    }

    /** Android 8 and 9: the system's own screen-lock confirmation screen. */
    private fun confirmCredential(activity: ComponentActivity, title: String, done: (Boolean) -> Unit) {
        val keyguard = activity.getSystemService(KeyguardManager::class.java) ?: return done(false)
        @Suppress("DEPRECATION")
        val intent = keyguard.createConfirmDeviceCredentialIntent(title, null) ?: return done(false)
        // Registered for this one request and dropped as soon as it answers.
        lateinit var launcher: ActivityResultLauncher<Intent>
        launcher = activity.activityResultRegistry.register(
            "umbreon-app-lock-${System.nanoTime()}",
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            launcher.unregister()
            done(result.resultCode == Activity.RESULT_OK)
        }
        runCatching { launcher.launch(intent) }.onFailure {
            launcher.unregister()
            done(false)
        }
    }

    private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
        is ComponentActivity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
