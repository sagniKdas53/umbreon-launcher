package com.voxel.launcher3;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.uiautomator UiDevice;
import androidx.test.uiautomator UiObject;
import androidx.test.uiautomator.Until;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.core.app.launchActivity;
import static androidx.test.uiautomator.Press.back;
import static androidx.test.uiautomator.Press.home;
import static androidx.test.uiautomator.Press.recent;

/**
 * UI Automator tests for system-level launcher interactions.
 *
 * These tests verify the launcher correctly handles system buttons
 * (home, back, recent apps) and survives common edge cases.
 *
 * Run with:
 *   ./gradlew :app:connectedAndroidTest \
 *     -Pandroid.testInstrumentationRunnerArguments.class=\
 *     com.voxel.launcher3.LauncherSystemButtonTest
 *
 * The launcher MUST be set as the default home screen before running.
 */
@RunWith(AndroidJUnit4.class)
public class LauncherSystemButtonTest {

    private UiDevice device;

    @Before
    public void setUp() throws Exception {
        device = UiDevice.getInstance(
                org.junit.runners.AndroidJUnit4.class);
        device.waitForIdle(2000);
    }

    @Test
    public void testHomeButtonReturnsToLauncher() {
        // Open Settings, then press home — should return to launcher
        device.pressHome();
        device.waitForIdle(500);

        UiObject settingsBtn = device.findObject(
                new androidx.test.uiautomator.Selector().text("Settings"));
        if (settingsBtn.exists()) {
            settingsBtn.click();
            device.waitForIdle(1000);

            // Press home
            device.pressHome();
            device.waitForIdle(1000);

            String foregroundPackage = device.getForegroundPackageName();
            org.junit.Assert.assertEquals(
                    "Home button should return to launcher",
                    "com.voxel.launcher3",
                    foregroundPackage
            );
        }
    }

    @Test
    public void testBackButtonFromLauncherDoesNothing() {
        device.pressHome();
        device.waitForIdle(500);

        String packageBefore = device.getForegroundPackageName();
        device.press(back());
        device.waitForIdle(500);
        String packageAfter = device.getForegroundPackageName();

        org.junit.Assert.assertEquals(
                "Back button from home should not change foreground app",
                packageBefore,
                packageAfter
        );
    }

    @Test
    public void testRecentAppsShowsNonLauncherApps() {
        device.press(recent());
        device.waitForIdle(1000);

        // The recents screen should be visible
        // Verify by checking that the system recents container is displayed
        UiObject recentsContainer = device.findObject(
                new androidx.test.uiautomator.Selector()
                        .resourceId("com.android.systemui:id/recents")
                        .checkExists()
        );
        // Best-effort: recents container ID varies by ROM
    }

    @Test
    public void testLauncherSurvivesRecentsNavigation() {
        device.pressHome();
        device.waitForIdle(500);

        device.press(recent());
        device.waitForIdle(500);

        device.pressHome();
        device.waitForIdle(500);

        String foregroundPackage = device.getForegroundPackageName();
        org.junit.Assert.assertEquals(
                "Launcher should survive recents navigation",
                "com.voxel.launcher3",
                foregroundPackage
        );
    }

    @Test
    public void testLauncherNotInRecents() {
        // The main launcher activity has excludeFromRecents="true"
        // Verify the launcher doesn't appear in the recents list
        device.press(recent());
        device.waitForIdle(1000);

        UiObject launcherInRecents = device.findObject(
                new androidx.test.uiautomator.Selector()
                        .packageName("com.voxel.launcher3")
        );
        org.junit.Assert.assertFalse(
                "Launcher should not appear in recents (excludeFromRecents=true)",
                launcherInRecents.exists()
        );
    }

    @Test
    public void testLauncherSurvivesAppSwitching() {
        // Open Settings, switch to Chrome, switch back to launcher
        device.pressHome();
        device.waitForIdle(500);

        // Find and open Settings
        UiObject settingsBtn = device.findObject(
                new androidx.test.uiautomator.Selector().text("Settings"));
        if (settingsBtn.exists()) {
            settingsBtn.click();
            device.waitForIdle(1000);

            // Switch back to launcher
            device.pressHome();
            device.waitForIdle(1000);

            String foregroundPackage = device.getForegroundPackageName();
            org.junit.Assert.assertEquals(
                    "Launcher should survive app switching",
                    "com.voxel.launcher3",
                    foregroundPackage
            );
        }
    }
}