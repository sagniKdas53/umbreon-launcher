package io.github.sagnikdas53.umbreon

import android.app.Application
import io.github.sagnikdas53.umbreon.data.AppRepository
import io.github.sagnikdas53.umbreon.data.FileBackup
import io.github.sagnikdas53.umbreon.data.IconCache
import io.github.sagnikdas53.umbreon.data.IconPacks
import io.github.sagnikdas53.umbreon.data.SettingsRepository
import io.github.sagnikdas53.umbreon.data.SeenStore
import io.github.sagnikdas53.umbreon.data.UsageStore
import io.github.sagnikdas53.umbreon.system.BadgeListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Owns the three long-lived singletons. There is no dependency-injection framework here on
 * purpose: a launcher is a single screen with three collaborators, and every millisecond of
 * cold start is visible to the user every time they press home.
 */
class UmbreonApp : Application() {

    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val apps: AppRepository by lazy { AppRepository(this, scope, iconPacks) }
    val iconPacks: IconPacks by lazy { IconPacks(this) }
    val icons: IconCache by lazy { IconCache(this, iconPacks) }
    val usage: UsageStore by lazy { UsageStore(this) }
    val seen: SeenStore by lazy { SeenStore(this) }
    val backup: FileBackup by lazy { FileBackup(this, settings) }

    override fun onCreate() {
        super.onCreate()
        apps.start()
        backup.start(scope)
        scope.launch(Dispatchers.Main) { apps.uninstalled.collect { (pkg, serial) -> settings.forgetUninstalled(pkg, serial) } }
        // Keep the notification listener in step with the badges setting however it changes:
        // the switch in settings, an import, or a restore from the backup folder.
        scope.launch(Dispatchers.Main) {
            settings.state.map { it.badges }.distinctUntilChanged().drop(1).collect { wanted ->
                BadgeListener.reconcile(this@UmbreonApp, wanted)
            }
        }
        // Whenever "most used apps" is off, by the switch, an import or already at start-up,
        // the launch counts are erased, so nothing lingers that the person believes is gone.
        // Checking at start-up also catches counts left by an older build or by a process
        // killed before an earlier clear finished. This runs off the main thread.
        scope.launch {
            settings.state.map { it.trackUsage }.distinctUntilChanged().collect { on ->
                if (!on) usage.clear()
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        icons.onTrimMemory(level)
    }
}
