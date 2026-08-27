package com.voxel.simplesearchlauncher.notification.extractors;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import com.voxel.simplesearchlauncher.notification.NotificationCount;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;

/* loaded from: classes2.dex */
public class GmailExtractor extends Extractor {
    String[] mAccounts;
    List<ContentObserver> mObservers;
    public static final String[] PERMISSIONS = {"android.permission.GET_ACCOUNTS", "com.google.android.gm.permission.READ_CONTENT_PROVIDER"};
    public static final List<String> SUPPORTED_LABELS = new ArrayList(Arrays.asList("^sq_ig_i_personal", "^iim", "^i"));
    public static final String[] FIELDS = {"canonicalName", "numUnreadConversations"};

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public String getConfigKey() {
        return "extractor.gmail";
    }

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public String getPackageId() {
        return "com.google.android.gm";
    }

    public GmailExtractor(Context context) {
        super(context);
        this.mObservers = new ArrayList();
    }

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public String[] getPermissions() {
        return PERMISSIONS;
    }

    public void setEnabledAccounts(String[] strArr) {
        resetObservers();
        this.mAccounts = strArr;
    }

    public String[] getEnabledAccounts() {
        return this.mAccounts;
    }

    private void resetObservers() {
        unregisterObserver();
        this.mObservers.clear();
    }

    private Uri getContentUri(String str) {
        return Uri.parse("content://com.google.android.gm/" + str + "/labels");
    }

    /* JADX WARN: Code restructure failed: missing block: B:16:0x003e, code lost:
    
        r1.put(r2, java.lang.Integer.valueOf(r8.getInt(r8.getColumnIndex("numUnreadConversations"))));
     */
    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public int getUnreadForAccount(java.lang.String r8) {
        /*
            r7 = this;
            android.content.Context r0 = r7.mContext
            android.content.ContentResolver r1 = r0.getContentResolver()
            android.net.Uri r2 = r7.getContentUri(r8)
            java.lang.String[] r3 = com.voxel.simplesearchlauncher.notification.extractors.GmailExtractor.FIELDS
            r4 = 0
            r5 = 0
            r6 = 0
            android.database.Cursor r8 = r1.query(r2, r3, r4, r5, r6)
            r0 = 0
            if (r8 != 0) goto L17
            return r0
        L17:
            java.util.HashMap r1 = new java.util.HashMap
            r1.<init>()
            boolean r2 = r8.isAfterLast()     // Catch: java.lang.Throwable -> L78
            if (r2 == 0) goto L26
            r8.close()
            return r0
        L26:
            boolean r2 = r8.moveToNext()     // Catch: java.lang.Throwable -> L78
            if (r2 == 0) goto L4f
            java.lang.String r2 = "canonicalName"
            int r2 = r8.getColumnIndex(r2)     // Catch: java.lang.Throwable -> L78
            java.lang.String r2 = r8.getString(r2)     // Catch: java.lang.Throwable -> L78
            java.util.List<java.lang.String> r3 = com.voxel.simplesearchlauncher.notification.extractors.GmailExtractor.SUPPORTED_LABELS     // Catch: java.lang.Throwable -> L78
            boolean r3 = r3.contains(r2)     // Catch: java.lang.Throwable -> L78
            if (r3 == 0) goto L26
            java.lang.String r3 = "numUnreadConversations"
            int r3 = r8.getColumnIndex(r3)     // Catch: java.lang.Throwable -> L78
            int r3 = r8.getInt(r3)     // Catch: java.lang.Throwable -> L78
            java.lang.Integer r3 = java.lang.Integer.valueOf(r3)     // Catch: java.lang.Throwable -> L78
            r1.put(r2, r3)     // Catch: java.lang.Throwable -> L78
        L4f:
            r8.close()
            java.util.List<java.lang.String> r8 = com.voxel.simplesearchlauncher.notification.extractors.GmailExtractor.SUPPORTED_LABELS
            java.util.Iterator r8 = r8.iterator()
        L58:
            boolean r2 = r8.hasNext()
            if (r2 == 0) goto L77
            java.lang.Object r2 = r8.next()
            java.lang.String r2 = (java.lang.String) r2
            boolean r3 = r1.containsKey(r2)
            if (r3 == 0) goto L58
            java.lang.Object r2 = r1.get(r2)
            java.lang.Integer r2 = (java.lang.Integer) r2
            int r2 = r2.intValue()
            if (r2 <= 0) goto L58
            return r2
        L77:
            return r0
        L78:
            r0 = move-exception
            r8.close()
            throw r0
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.voxel.simplesearchlauncher.notification.extractors.GmailExtractor.getUnreadForAccount(java.lang.String):int");
    }

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public NotificationCount extractNotificationInfo() {
        NotificationCount notificationCount = new NotificationCount(getPackageId(), null);
        String[] strArr = this.mAccounts;
        if (strArr == null) {
            return notificationCount;
        }
        notificationCount.count = 0;
        for (String str : strArr) {
            notificationCount.count += getUnreadForAccount(str);
        }
        return notificationCount;
    }

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public void registerObserver() {
        String[] strArr = this.mAccounts;
        if (strArr == null) {
            return;
        }
        for (String str : strArr) {
            ContentObserver contentObserver = new ContentObserver(this.mHandler) { // from class: com.voxel.simplesearchlauncher.notification.extractors.GmailExtractor.1
                @Override // android.database.ContentObserver
                public void onChange(boolean z) {
                    onChange(z, null);
                }

                @Override // android.database.ContentObserver
                public void onChange(boolean z, Uri uri) {
                    GmailExtractor.this.notifyListener();
                }
            };
            this.mObservers.add(contentObserver);
            this.mContext.getContentResolver().registerContentObserver(getContentUri(str), true, contentObserver);
        }
    }

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public void unregisterObserver() {
        List<ContentObserver> list = this.mObservers;
        if (list == null) {
            return;
        }
        Iterator<ContentObserver> it = list.iterator();
        while (it.hasNext()) {
            this.mContext.getContentResolver().unregisterContentObserver(it.next());
        }
    }

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public boolean isConfigured() {
        String[] strArr = this.mAccounts;
        return strArr != null && strArr.length > 0;
    }

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public String getConfig() {
        String[] strArr = this.mAccounts;
        if (strArr == null || strArr.length == 0) {
            return null;
        }
        try {
            return new JSONArray(strArr).toString();
        } catch (JSONException unused) {
            return null;
        }
    }

    @Override // com.voxel.simplesearchlauncher.notification.extractors.Extractor
    public void setConfig(String str) {
        if (str == null) {
            this.mAccounts = new String[0];
            return;
        }
        try {
            JSONArray jSONArray = new JSONArray(str);
            this.mAccounts = new String[jSONArray.length()];
            for (int i = 0; i < jSONArray.length(); i++) {
                this.mAccounts[i] = jSONArray.getString(i);
            }
        } catch (JSONException unused) {
        }
    }
}
