package io.github.sagnikdas53.umbreon.data

import io.github.sagnikdas53.umbreon.R
import io.github.sagnikdas53.umbreon.UmbreonApp

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.View
import android.widget.Toast

/**
 * Every way the launcher hands control to another app. All of them route through
 * [LauncherApps] where possible so that work-profile apps behave correctly.
 */
object LauncherActions {

    fun launch(context: Context, entry: AppEntry, bounds: Rect?, source: View? = null) {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val options = openAnimation(context, source, bounds)
        val started = launcherApps != null && runCatching {
            launcherApps.startMainActivity(entry.componentName, entry.user, bounds, options)
            true
        }.getOrDefault(false)
        if (started) return

        if (!isOwnUser(entry)) {
            // The fallback below cannot carry a profile, so it would open the personal copy of a
            // work app. Saying nothing happened beats opening a different app than the one tapped.
            toast(context, "Could not open that app")
            return
        }
        startFallback(context, entry.componentName, bounds)
    }

    /**
     * Last resort when [LauncherApps] refuses. A bare component [Intent] is always started as the
     * launcher's own user, so callers must have established that the entry belongs to it.
     */
    private fun startFallback(context: Context, component: ComponentName, bounds: Rect?) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        intent.sourceBounds = bounds
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            toast(context, "Could not open that app")
        } catch (_: SecurityException) {
            toast(context, "Could not open that app")
        }
    }

    fun openAppInfo(context: Context, entry: AppEntry, bounds: Rect?) {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val handled = launcherApps != null && runCatching {
            launcherApps.startAppDetailsActivity(entry.componentName, entry.user, bounds, null)
            true
        }.getOrDefault(false)
        if (handled) return

        if (!isOwnUser(entry)) {
            // Same reasoning as launch(): this would show the personal copy's settings page.
            toast(context, "Could not open app info")
            return
        }
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", entry.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(context, intent)
    }

    fun uninstall(context: Context, entry: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE)
            .setData(Uri.fromParts("package", entry.packageName, entry.componentName.className))
            .putExtra(Intent.EXTRA_USER, entry.user)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(context, intent, "This app cannot be uninstalled")
    }

    /** Whether [entry] belongs to the profile the launcher itself runs in. */
    private fun isOwnUser(entry: AppEntry): Boolean = entry.user == Process.myUserHandle()

    /** System apps that were never updated cannot be removed, so the option is hidden for them. */
    fun isUninstallable(entry: AppEntry): Boolean {
        val flags = entry.info.applicationInfo.flags
        val system = flags and ApplicationInfo.FLAG_SYSTEM != 0
        val updatedSystem = flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
        return !system || updatedSystem
    }

    fun shortcuts(context: Context, entry: AppEntry): List<ShortcutInfo> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        // Only the active home app is allowed to read shortcuts.
        if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) return emptyList()

        val query = LauncherApps.ShortcutQuery()
            .setPackage(entry.packageName)
            .setActivity(entry.componentName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        return runCatching { launcherApps.getShortcuts(query, entry.user) }
            .getOrNull()
            .orEmpty()
            .filter { it.isEnabled }
            .sortedBy { it.rank }
    }

    fun startShortcut(context: Context, shortcut: ShortcutInfo, bounds: Rect?, source: View? = null) {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return
        runCatching {
            launcherApps.startShortcut(shortcut, bounds, openAnimation(context, source, bounds))
        }.onFailure { toast(context, "Could not open that shortcut") }
    }

    fun shortcutLabel(shortcut: ShortcutInfo): String =
        (shortcut.longLabel ?: shortcut.shortLabel)?.toString().orEmpty()

    fun openWallpaperPicker(context: Context) {
        val intent = Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val chooser = Intent.createChooser(intent, "Wallpaper")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(context, chooser, "No wallpaper picker on this device")
    }

    /** A system settings page found through search. */
    fun openSettingsPage(context: Context, action: String) {
        safeStart(context, Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), "This device has no such settings page")
    }

    /** Opens a contact in the system contacts app. Only the contact's own URI is passed on. */
    fun openContact(context: Context, uri: android.net.Uri) {
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(context, intent, "No contacts app found")
    }

    /** Opens the dialer with [number] filled in. Nothing is called until the person presses call. */
    fun dial(context: Context, number: String) {
        val intent = Intent(Intent.ACTION_DIAL, android.net.Uri.fromParts("tel", number, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(context, intent, "No phone app found")
    }

    /**
     * Calls [number] at once if the person allowed Umbreon to place calls, otherwise opens the
     * dialer with it filled in, as [dial] does.
     */
    fun call(context: Context, number: String) {
        val allowed = context.checkSelfPermission(android.Manifest.permission.CALL_PHONE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!allowed) return dial(context, number)
        val intent = Intent(Intent.ACTION_CALL, android.net.Uri.fromParts("tel", number, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure { dial(context, number) }
    }

    /**
     * Opens the app store chooser for installing into Private Space, the same thing the system's
     * own launcher offers. Android 15+ only; the store, not Umbreon, does any downloading.
     */
    fun installInPrivateSpace(context: Context, user: android.os.UserHandle) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return
        runCatching {
            val sender = launcherApps.getAppMarketActivityIntent(null, user) ?: error("no store")
            context.startIntentSender(sender, null, 0, 0, 0)
        }.onFailure { toast(context, "No app store found") }
    }

    fun openHomeSettings(context: Context) {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(context, intent, "Open Settings to choose a default launcher")
    }

    fun openClock(context: Context) {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(context, intent, "No clock app found")
    }

    fun openCalendar(context: Context) {
        val uri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(System.currentTimeMillis().toString())
            .build()
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(context, intent, "No calendar app found")
    }

    /**
     * The animation the "App animations" setting asks for. SYSTEM zooms the opening app out of the
     * icon the user tapped; without a source view the platform still gets [Rect] source bounds,
     * which Android 12+ uses to place the splash-screen icon.
     */
    private fun openAnimation(context: Context, source: View?, bounds: Rect?): Bundle? {
        val transition = (context.applicationContext as? UmbreonApp)?.settings?.current?.appTransition
        when (transition) {
            AppTransition.FADE -> return runCatching {
                ActivityOptions.makeCustomAnimation(context, R.anim.umbreon_fade_in, R.anim.umbreon_hold).toBundle()
            }.getOrNull()
            AppTransition.NONE -> return runCatching {
                ActivityOptions.makeCustomAnimation(context, R.anim.umbreon_none, R.anim.umbreon_none).toBundle()
            }.getOrNull()
            else -> Unit
        }
        if (source == null || bounds == null || !source.isAttachedToWindow) return null
        val location = IntArray(2)
        source.getLocationOnScreen(location)
        return runCatching {
            ActivityOptions.makeScaleUpAnimation(
                source,
                bounds.left - location[0],
                bounds.top - location[1],
                bounds.width(),
                bounds.height(),
            ).toBundle()
        }.getOrNull()
    }

    private fun safeStart(context: Context, intent: Intent, failureMessage: String = "Nothing can handle that") {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            toast(context, failureMessage)
        } catch (_: SecurityException) {
            toast(context, failureMessage)
        }
    }

    private fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
