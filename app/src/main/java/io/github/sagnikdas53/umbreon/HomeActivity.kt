package io.github.sagnikdas53.umbreon

import android.os.Build
import androidx.compose.runtime.LaunchedEffect
import io.github.sagnikdas53.umbreon.data.AppTransition

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sagnikdas53.umbreon.ui.LauncherRoot
import io.github.sagnikdas53.umbreon.ui.LauncherViewModel
import io.github.sagnikdas53.umbreon.ui.LocalIconCache
import io.github.sagnikdas53.umbreon.ui.theme.UmbreonTheme
import io.github.sagnikdas53.umbreon.widget.WidgetHostController

/**
 * The launcher itself. A single activity: pressing home while an app is open brings this back
 * through [onNewIntent] rather than recreating anything, which is what makes home feel instant.
 */
class HomeActivity : ComponentActivity() {

    private lateinit var widgets: WidgetHostController

    /** Bumped every time the user presses home, so the UI can return to a clean state. */
    private val homeRequests = mutableIntStateOf(0)

    /** Bumped instead of [homeRequests] when home is pressed while home is already in front. */
    private val homeOnHomeRequests = mutableIntStateOf(0)

    private var hasFocus = false

    /** Bumped when something asks for launcher preferences while we are already running. */
    private val settingsRequests = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as UmbreonApp
        widgets = WidgetHostController(this, app.settings)
        val startInSettings = intent?.action == Intent.ACTION_APPLICATION_PREFERENCES

        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            LaunchedEffect(settings.appTransition) { applyTransition(settings.appTransition) }
            UmbreonTheme(settings) {
                CompositionLocalProvider(LocalIconCache provides app.icons) {
                    LauncherRoot(
                        viewModel = viewModel<LauncherViewModel>(),
                        controller = widgets,
                        homeRequests = homeRequests.intValue,
                        settingsRequests = settingsRequests.intValue,
                        homeOnHomeRequests = homeOnHomeRequests.intValue,
                        startInSettings = startInSettings,
                    )
                }
            }
        }
    }

    /**
     * Makes the home window itself fade or cut when apps open over it and close back to it,
     * instead of the device's default slide. The window's animation style covers every Android
     * version; Android 14+ also takes a per-activity override, which some skins honour over it.
     */
    private fun applyTransition(transition: AppTransition) {
        val style = when (transition) {
            AppTransition.SYSTEM -> 0
            AppTransition.FADE -> R.style.Animation_Umbreon_Fade
            AppTransition.NONE -> R.style.Animation_Umbreon_None
        }
        // Covers Umbreon's own windows and, with LauncherActions.openAnimation, opening apps. Returning
        // home from another app is a cross-task transition, which Android 14+ animates itself.
        window.setWindowAnimations(style)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (transition == AppTransition.SYSTEM) {
                clearOverrideActivityTransition(OVERRIDE_TRANSITION_OPEN)
                clearOverrideActivityTransition(OVERRIDE_TRANSITION_CLOSE)
            } else {
                val enter = if (transition == AppTransition.FADE) R.anim.umbreon_fade_in else R.anim.umbreon_none
                val exit = if (transition == AppTransition.FADE) R.anim.umbreon_fade_out else R.anim.umbreon_none
                overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, enter, exit)
                overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, enter, exit)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgets.onStart()
        // Package changes that happened while the launcher was not visible.
        (application as UmbreonApp).apps.reload()
    }

    override fun onStop() {
        super.onStop()
        widgets.onStop()
        // Hidden apps lock again whenever the launcher leaves the screen.
        io.github.sagnikdas53.umbreon.system.AppLock.relock()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Being singleTask, every later launch lands here rather than in onCreate, so the
        // preferences filter only works if this looks at what it was actually asked for.
        if (intent.action == Intent.ACTION_APPLICATION_PREFERENCES) {
            settingsRequests.intValue++
        } else if (hasFocus && intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT == 0) {
            // The same test Launcher3 uses: focused and not just brought back from another app.
            homeOnHomeRequests.intValue++
        } else {
            homeRequests.intValue++
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        this.hasFocus = hasFocus
    }

    @Deprecated("Required by the widget bind and configure flows, which use fixed request codes")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        widgets.onActivityResult(requestCode, resultCode, data)
    }
}
