package com.voxel.launcher3;

import android.content.Context;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.Point;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.WindowManager;
import com.voxel.launcher3.DeviceProfile;
import com.voxel.launcher3.LauncherSettings;
import com.voxel.launcher3.compat.LauncherAppsCompat;
import com.voxel.launcher3.compat.PackageInstallerCompat;
import com.voxel.simplesearchlauncher.model.managers.SettingsStorage;
import com.voxel.simplesearchlauncher.settings.LayoutSettingsManager;
import is.shortcut.R;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;

/* loaded from: classes.dex */
public class LauncherAppState implements DeviceProfile.DeviceProfileCallbacks {
    private static LauncherAppState INSTANCE;
    private static Context sContext;
    private static WeakReference<LauncherProvider> sLauncherProvider;
    private static CountDownLatch sLauncherProviderCountDownLatch = new CountDownLatch(1);
    private DynamicGrid mDynamicGrid;
    private IconCache mIconCache;
    private boolean mIsScreenLarge;
    LayoutSettingsManager mLayoutSettingsManager;
    private LauncherModel mModel;
    private float mScreenDensity;
    private boolean mWallpaperChangedSinceLastCheck;
    private final WidgetPreviewLoader mWidgetCache;
    private int mLongPressTimeout = 300;
    private final ContentObserver mFavoritesObserver = new ContentObserver(new Handler()) { // from class: com.voxel.launcher3.LauncherAppState.1
        @Override // android.database.ContentObserver
        public void onChange(boolean z) {
            LauncherAppState.this.mModel.resetLoadedState(false, true);
            LauncherAppState.this.mModel.startLoaderFromBackground();
        }
    };

    public static String getSharedPreferencesKey() {
        return "com.voxel.launcher3.prefs";
    }

    public static boolean isDisableAllApps() {
        return false;
    }

    public static boolean isDogfoodBuild() {
        return false;
    }

    public static LauncherAppState getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new LauncherAppState();
        }
        return INSTANCE;
    }

    public static LauncherAppState getInstanceNoCreate() {
        return INSTANCE;
    }

    public Context getContext() {
        return sContext;
    }

    public static void setApplicationContext(Context context) {
        if (sContext != null) {
            Log.w("Launcher", "setApplicationContext called twice! old=" + sContext + " new=" + context);
        }
        sContext = context.getApplicationContext();
    }

    private LauncherAppState() {
        if (sContext == null) {
            throw new IllegalStateException("LauncherAppState inited before app context set");
        }
        Log.v("Launcher", "LauncherAppState inited");
        if (sContext.getResources().getBoolean(R.bool.debug_memory_enabled)) {
            MemoryTracker.startTrackingMe(sContext, "L");
        }
        this.mIsScreenLarge = isScreenLarge(sContext.getResources());
        this.mScreenDensity = sContext.getResources().getDisplayMetrics().density;
        this.mIconCache = new IconCache(sContext);
        this.mWidgetCache = WidgetPreviewLoaderFactory.createWidgetPreviewLoader(sContext, this.mIconCache);
        this.mModel = new LauncherModel(this, this.mIconCache);
        LauncherAppsCompat.getInstance(sContext).addOnAppsChangedCallback(this.mModel);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.LOCALE_CHANGED");
        intentFilter.addAction("android.intent.action.CONFIGURATION_CHANGED");
        sContext.registerReceiver(this.mModel, intentFilter);
        if (sContext.getResources().getBoolean(R.bool.widget_enabled)) {
            return;
        }
        sContext.getContentResolver().registerContentObserver(LauncherSettings.Favorites.CONTENT_URI, true, this.mFavoritesObserver);
    }

    LauncherModel setLauncher(Launcher launcher) {
        LauncherModel launcherModel = this.mModel;
        if (launcherModel == null) {
            throw new IllegalStateException("setLauncher() called before init()");
        }
        launcherModel.initialize(launcher);
        return this.mModel;
    }

    public IconCache getIconCache() {
        return this.mIconCache;
    }

    public LauncherModel getModel() {
        return this.mModel;
    }

    static void setLauncherProvider(LauncherProvider launcherProvider) {
        sLauncherProviderCountDownLatch.countDown();
        sLauncherProvider = new WeakReference<>(launcherProvider);
    }

    static LauncherProvider getLauncherProvider() {
        return sLauncherProvider.get();
    }

    static LauncherProvider getLauncherProviderSafe() {
        try {
            sLauncherProviderCountDownLatch.await();
        } catch (InterruptedException unused) {
        }
        return sLauncherProvider.get();
    }

    public DeviceProfile initDynamicGrid(Context context) {
        int i;
        Point point = new Point();
        Point point2 = new Point();
        Point point3 = new Point();
        Display defaultDisplay = ((WindowManager) context.getSystemService("window")).getDefaultDisplay();
        defaultDisplay.getCurrentSizeRange(point, point2);
        defaultDisplay.getRealSize(point3);
        DisplayMetrics displayMetrics = new DisplayMetrics();
        defaultDisplay.getMetrics(displayMetrics);
        int min = Math.min(point.x, point.y);
        int min2 = Math.min(point2.x, point2.y);
        int i2 = point3.x;
        int i3 = point3.y;
        int i4 = displayMetrics.widthPixels;
        int i5 = displayMetrics.heightPixels;
        if (this.mDynamicGrid == null) {
            i = i5;
            this.mDynamicGrid = new DynamicGrid(context, context.getResources(), min, min2, i2, i3, i4, i5, this.mLayoutSettingsManager.getStoredCellParams(), SettingsStorage.getInstance().getSearchBarDesktopEnabled());
            this.mDynamicGrid.getDeviceProfile().addCallback(this);
        } else {
            i = i5;
        }
        DeviceProfile deviceProfile = this.mDynamicGrid.getDeviceProfile();
        deviceProfile.updateFromConfiguration(context, context.getResources(), i2, i3, i4, i);
        return deviceProfile;
    }

    public WidgetPreviewLoader getWidgetCache() {
        return this.mWidgetCache;
    }

    public DynamicGrid getDynamicGrid() {
        return this.mDynamicGrid;
    }

    public boolean isScreenLarge() {
        return this.mIsScreenLarge;
    }

    public static boolean isScreenLarge(Resources resources) {
        return resources.getBoolean(R.bool.is_large_tablet);
    }

    public static boolean isScreenLandscape(Context context) {
        return context.getResources().getConfiguration().orientation == 2;
    }

    public float getScreenDensity() {
        return this.mScreenDensity;
    }

    public int getLongPressTimeout() {
        return this.mLongPressTimeout;
    }

    public boolean hasWallpaperChangedSinceLastCheck() {
        boolean z = this.mWallpaperChangedSinceLastCheck;
        this.mWallpaperChangedSinceLastCheck = false;
        return z;
    }

    @Override // com.voxel.launcher3.DeviceProfile.DeviceProfileCallbacks
    public void onAvailableSizeChanged(DeviceProfile deviceProfile) {
        Utilities.setIconSize(deviceProfile.unscaledIconSizePx);
    }

    public void setPackageState(ArrayList<PackageInstallerCompat.PackageInstallInfo> arrayList) {
        this.mModel.setPackageState(arrayList);
    }

    public void updatePackageBadge(String str) {
        this.mModel.updatePackageBadge(str);
    }
}
