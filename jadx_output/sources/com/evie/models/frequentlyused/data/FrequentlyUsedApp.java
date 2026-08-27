package com.evie.models.frequentlyused.data;

import android.content.ComponentName;
import com.evie.models.frequentlyused.SpecialAppsList;
import com.google.gson.annotations.SerializedName;

/* loaded from: classes.dex */
public class FrequentlyUsedApp {

    @SerializedName("activity")
    public final String className;

    @SerializedName("package")
    public final String packageName;

    public FrequentlyUsedApp(String str, String str2) {
        this.packageName = str;
        this.className = str2;
    }

    public String toString() {
        return "FrequentlyUsedApp(packageName=" + getPackageName() + ", className=" + getClassName() + ")";
    }

    public String getPackageName() {
        return this.packageName;
    }

    public String getClassName() {
        if (SpecialAppsList.ALWAYS_USE_DEFAULT.contains(getPackageName())) {
            return null;
        }
        return this.className;
    }

    public ComponentName toComponentName() {
        return new ComponentName(this.packageName, this.className);
    }

    public boolean equals(Object obj) {
        return (obj instanceof FrequentlyUsedApp) && ((FrequentlyUsedApp) obj).packageName.equals(this.packageName);
    }

    public int hashCode() {
        return this.packageName.hashCode();
    }
}
