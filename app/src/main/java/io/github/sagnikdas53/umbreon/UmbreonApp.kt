package io.github.sagnikdas53.umbreon

import android.app.Application
import io.github.sagnikdas53.umbreon.data.AppRepository
import io.github.sagnikdas53.umbreon.data.FileBackup
import io.github.sagnikdas53.umbreon.data.IconCache
import io.github.sagnikdas53.umbreon.data.IconPacks
import io.github.sagnikdas53.umbreon.data.SettingsRepository
import io.github.sagnikdas53.umbreon.data.SeenStore
import io.github.sagnikdas53.umbreon.data.UsageStore
import kotlinx.coroutines.CoroutineScope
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
    val apps: AppRepository by lazy { AppRepository(this, scope) }
    val iconPacks: IconPacks by lazy { IconPacks(this) }
    val icons: IconCache by lazy { IconCache(this, iconPacks) }
    val usage: UsageStore by lazy { UsageStore(this) }
    val seen: SeenStore by lazy { SeenStore(this) }
    val backup: FileBackup by lazy { FileBackup(this, settings) }

    override fun onCreate() {
        super.onCreate()
        apps.start()
        backup.start(scope)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        icons.onTrimMemory(level)
    }
}
