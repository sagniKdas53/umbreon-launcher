package io.github.sagnikdas53.umbreon.system

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import io.github.sagnikdas53.umbreon.data.GestureAction
import java.lang.ref.WeakReference

/**
 * An optional accessibility service whose only job is to perform system actions for home-screen
 * gestures: lock the screen, pull down notifications or quick settings, show recent apps.
 *
 * It asks for no events and cannot read window content (see accessibility_service.xml), so it
 * never sees what is on screen. Locking through it keeps fingerprint and face unlock working,
 * unlike the device-admin lock other launchers use.
 */
class UmbreonAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        current = WeakReference(this)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (current?.get() === this) current = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (current?.get() === this) current = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var current: WeakReference<UmbreonAccessibilityService>? = null

        val isRunning: Boolean get() = current?.get() != null

        /** Whether the person has switched the service on in system settings. */
        fun isEnabled(context: Context): Boolean {
            if (isRunning) return true
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()
            val ours = ComponentName(context, UmbreonAccessibilityService::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == ours }
        }

        fun openSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        /** Android version too old for this action, even with the service on. */
        fun isSupported(action: GestureAction): Boolean =
            action != GestureAction.LOCK_SCREEN || Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

        /** Performs [action] if the service is running. Returns false if it could not. */
        fun perform(action: GestureAction): Boolean {
            val service = current?.get() ?: return false
            val global = when (action) {
                GestureAction.NOTIFICATIONS -> GLOBAL_ACTION_NOTIFICATIONS
                GestureAction.QUICK_SETTINGS -> GLOBAL_ACTION_QUICK_SETTINGS
                GestureAction.RECENTS -> GLOBAL_ACTION_RECENTS
                GestureAction.LOCK_SCREEN ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) GLOBAL_ACTION_LOCK_SCREEN else return false
                else -> return false
            }
            return service.performGlobalAction(global)
        }
    }
}
