package com.voxel.launcher3;

import androidx.test.uiautomator UiDevice;
import androidx.test.uiautomatorpress.Until;

/**
 * Helper methods for simulating user gestures in Espresso/UI Automator tests.
 */
public class PosesViewActions {

    private static final int SWIPE_DELAY_MS = 200;

    /**
     * Swipe up from the bottom of the screen (opens app drawer).
     */
    public static void swipeUp() {
        try {
            UiDevice device = UiDevice.getInstance(
                    org.junit.runners.AndroidJUnit4.class);
            int width = device.getDisplayWidth();
            int height = device.getDisplayHeight();
            device.swipe(
                    width / 2, height,        // start: bottom center
                    width / 2, height * 3 / 4, // end: 25% up
                    10
            );
            Thread.sleep(SWIPE_DELAY_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Long-press at a screen position (x, y) in pixels.
     */
    public static void longPressAtPosition(int x, int y) {
        try {
            UiDevice device = UiDevice.getInstance(
                    org.junit.runners.AndroidJUnit4.class);
            device.swipe(x, y, x, y, 100); // 100ms = long press
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
