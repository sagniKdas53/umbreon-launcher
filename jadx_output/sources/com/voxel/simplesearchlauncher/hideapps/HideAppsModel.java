package com.voxel.simplesearchlauncher.hideapps;

import android.content.Context;
import android.content.SharedPreferences;
import com.evie.search.AppAvailabilityProvider;
import com.voxel.simplesearchlauncher.model.AppsInfoDataHelper;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/* loaded from: classes2.dex */
public class HideAppsModel implements AppAvailabilityProvider {
    private AppsInfoDataHelper mAppsInfoDataHelper;
    private HashMap<String, Set<String>> mHiddenApps = new HashMap<>();
    private boolean mLoaded;
    private SharedPreferences mPrefs;

    public HideAppsModel(Context context) {
        this.mAppsInfoDataHelper = new AppsInfoDataHelper(context);
        this.mPrefs = context.getSharedPreferences("hide_apps", 0);
    }

    public List<AppsInfoDataHelper.AppInfo> getAllApps() {
        HashMap<String, Set<String>> hashMap = new HashMap<>();
        List<AppsInfoDataHelper.AppInfo> allApps = this.mAppsInfoDataHelper.getAllApps();
        for (AppsInfoDataHelper.AppInfo appInfo : allApps) {
            if (appInfo.hidden) {
                Set<String> set = hashMap.get(appInfo.packageName);
                if (set == null) {
                    set = new HashSet<>();
                    hashMap.put(appInfo.packageName, set);
                }
                set.add(appInfo.activityName);
            }
        }
        this.mHiddenApps = hashMap;
        this.mLoaded = true;
        return allApps;
    }

    public boolean isHidden(String str, String str2) {
        if (!this.mLoaded) {
            getAllApps();
        }
        Set<String> set = this.mHiddenApps.get(str);
        if (set == null) {
            return false;
        }
        return set.contains(str2);
    }

    public void setHidden(String str, String str2, boolean z) {
        AppsInfoDataHelper.AppInfo app = this.mAppsInfoDataHelper.getApp(str, str2);
        if (app != null) {
            app.hidden = z;
            this.mAppsInfoDataHelper.update(app);
        }
        synchronized (this.mHiddenApps) {
            Set<String> set = this.mHiddenApps.get(str);
            if (z) {
                if (set == null) {
                    set = new HashSet<>();
                    this.mHiddenApps.put(str, set);
                }
                set.add(str2);
            } else if (set != null) {
                set.remove(str2);
            }
        }
    }

    public boolean isHiddenSearchable() {
        return this.mPrefs.getBoolean("searchable", true);
    }

    public void setHiddenSearchable(boolean z) {
        this.mPrefs.edit().putBoolean("searchable", z).apply();
    }

    @Override // com.evie.search.AppAvailabilityProvider
    public boolean isHiddenFromSearch(String str, String str2) {
        if (isHidden(str, str2)) {
            return !isHiddenSearchable();
        }
        return false;
    }

    @Override // com.evie.search.AppAvailabilityProvider
    public boolean isHiddenFromBrowse(String str, String str2) {
        return isHidden(str, str2);
    }
}
