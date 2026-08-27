package com.voxel.launcher3.shortcuts;

import android.content.ComponentName;
import android.content.res.Resources;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import com.voxel.launcher3.compat.UserHandleCompat;

/* loaded from: classes.dex */
public class DeepShortcutParser {
    private static final String TAG = "DeepShortcutParser";

    /* JADX WARN: Code restructure failed: missing block: B:132:0x01ef, code lost:
    
        if ((r21 instanceof android.content.res.XmlResourceParser) != false) goto L100;
     */
    /* JADX WARN: Code restructure failed: missing block: B:137:0x01fa, code lost:
    
        if ((r21 instanceof android.content.res.XmlResourceParser) != false) goto L100;
     */
    /* JADX WARN: Code restructure failed: missing block: B:21:0x01e2, code lost:
    
        if ((r21 instanceof android.content.res.XmlResourceParser) != false) goto L100;
     */
    /* JADX WARN: Code restructure failed: missing block: B:22:0x01fc, code lost:
    
        ((android.content.res.XmlResourceParser) r21).close();
     */
    /* JADX WARN: Code restructure failed: missing block: B:87:0x00fa, code lost:
    
        r17 = r8;
     */
    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static java.util.List<com.voxel.launcher3.shortcuts.DeepShortcutInfoCompatV16> parseShortcutsFile(android.content.res.Resources r18, android.content.pm.ActivityInfo r19, java.lang.String r20, org.xmlpull.v1.XmlPullParser r21) {
        /*
            Method dump skipped, instructions count: 528
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.voxel.launcher3.shortcuts.DeepShortcutParser.parseShortcutsFile(android.content.res.Resources, android.content.pm.ActivityInfo, java.lang.String, org.xmlpull.v1.XmlPullParser):java.util.List");
    }

    private static DeepShortcutInfoCompatV16 parseShortcutAttributes(Resources resources, AttributeSet attributeSet, String str, ComponentName componentName, int i, int i2) {
        String attributeValue = attributeSet.getAttributeValue("http://schemas.android.com/apk/res/android", "shortcutId");
        boolean attributeBooleanValue = attributeSet.getAttributeBooleanValue("http://schemas.android.com/apk/res/android", "enabled", true);
        int attributeResourceValue = attributeSet.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "icon", 0);
        int attributeResourceValue2 = attributeSet.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "shortcutShortLabel", 0);
        int attributeResourceValue3 = attributeSet.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "shortcutLongLabel", 0);
        int attributeResourceValue4 = attributeSet.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "shortcutDisabledMessage", 0);
        if (TextUtils.isEmpty(attributeValue)) {
            Log.w(TAG, "android:shortcutId must be provided. activity=" + componentName);
            return null;
        }
        if (attributeResourceValue2 == 0) {
            Log.w(TAG, "android:shortcutShortLabel must be provided. activity=" + componentName);
            return null;
        }
        return createShortcutFromManifest(resources, i, attributeValue, str, componentName, attributeResourceValue2, attributeResourceValue3, attributeResourceValue4, i2, attributeResourceValue, attributeBooleanValue);
    }

    private static DeepShortcutInfoCompatV16 createShortcutFromManifest(Resources resources, int i, String str, String str2, ComponentName componentName, int i2, int i3, int i4, int i5, int i6, boolean z) {
        DeepShortcutInfoCompatV16 deepShortcutInfoCompatV16 = new DeepShortcutInfoCompatV16();
        deepShortcutInfoCompatV16.mUserHandle = UserHandleCompat.myUserHandle();
        deepShortcutInfoCompatV16.mId = str;
        deepShortcutInfoCompatV16.mPackage = str2;
        deepShortcutInfoCompatV16.mActivity = componentName;
        deepShortcutInfoCompatV16.mRank = i5;
        deepShortcutInfoCompatV16.mEnabled = z;
        if (i2 != 0) {
            deepShortcutInfoCompatV16.mShortLabel = resources.getString(i2);
        }
        if (i3 != 0) {
            deepShortcutInfoCompatV16.mLongLabel = resources.getString(i3);
        }
        if (i4 != 0) {
            deepShortcutInfoCompatV16.mDisabledMessage = resources.getString(i4);
        }
        deepShortcutInfoCompatV16.mIconResId = i6;
        return deepShortcutInfoCompatV16;
    }
}
