package com.evie.common.iconpack;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import com.evie.common.iconpack.shader.IconPackShader;
import com.voxel.simplesearchlauncher.utils.BitmapUtil;
import io.fabric.sdk.android.services.events.EventsFilesManager;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/* loaded from: classes.dex */
public class IconPackFilter {
    private static final String TAG = "IconPackFilter";
    private final Context mContext;
    private final String mPackageName;
    private final int mVersionCode;
    private int totalIcons;
    private boolean mAppFilterLoaded = false;
    private HashMap<String, String> mAppFilterDrawables = new HashMap<>();
    private HashMap<String, String> mCalendarPrefixes = new HashMap<>();
    private boolean mDrawableListLoaded = false;
    private boolean mDrawableListVerified = false;
    private final List<String> mDrawableList = new ArrayList();
    private final List<Bitmap> mBackImages = new ArrayList();
    private Bitmap mMaskImage = null;
    private Bitmap mFrontImage = null;
    private float mFactor = 1.0f;
    private IconPackShader mShader = null;
    Resources iconPackres = null;

    public IconPackFilter(Context context, String str, int i) {
        this.mContext = context;
        this.mPackageName = str;
        this.mVersionCode = i;
        load();
    }

    /* JADX WARN: Removed duplicated region for block: B:12:0x0055 A[Catch: IOException -> 0x01b5, XmlPullParserException -> 0x01be, NameNotFoundException -> 0x01c7, TryCatch #4 {IOException -> 0x01b5, blocks: (B:7:0x000b, B:9:0x0023, B:12:0x0055, B:16:0x005e, B:18:0x006b, B:20:0x0071, B:22:0x007d, B:24:0x0087, B:26:0x008c, B:31:0x008f, B:33:0x009b, B:35:0x00a1, B:37:0x00ad, B:41:0x00b9, B:43:0x00c5, B:45:0x00cb, B:47:0x00d7, B:51:0x00e3, B:53:0x00ef, B:55:0x00f5, B:58:0x0101, B:64:0x0113, B:67:0x0121, B:69:0x0127, B:71:0x0133, B:73:0x0148, B:74:0x0138, B:76:0x0144, B:80:0x014b, B:82:0x0153, B:85:0x015e, B:88:0x016c, B:90:0x0172, B:92:0x017e, B:95:0x0197, B:97:0x019c, B:100:0x0183, B:102:0x018f, B:30:0x019f, B:107:0x01a5, B:117:0x004c), top: B:6:0x000b }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void load() {
        /*
            Method dump skipped, instructions count: 464
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.evie.common.iconpack.IconPackFilter.load():void");
    }

    /* JADX WARN: Removed duplicated region for block: B:16:0x0059 A[Catch: IOException -> 0x0096, XmlPullParserException -> 0x009f, NameNotFoundException -> 0x00a8, all -> 0x00b2, TryCatch #2 {IOException -> 0x0096, blocks: (B:11:0x000f, B:13:0x0027, B:16:0x0059, B:20:0x0062, B:23:0x0070, B:25:0x0076, B:27:0x0082, B:29:0x0086, B:32:0x0089, B:34:0x008e, B:38:0x0093, B:49:0x0050), top: B:10:0x000f, outer: #1 }] */
    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void loadDrawableList() {
        /*
            r8 = this;
            java.util.List<java.lang.String> r0 = r8.mDrawableList
            monitor-enter(r0)
            boolean r1 = r8.mDrawableListLoaded     // Catch: java.lang.Throwable -> Lb2
            if (r1 == 0) goto L9
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Lb2
            return
        L9:
            android.content.Context r1 = r8.mContext     // Catch: java.lang.Throwable -> Lb2
            android.content.pm.PackageManager r1 = r1.getPackageManager()     // Catch: java.lang.Throwable -> Lb2
            java.lang.String r2 = r8.mPackageName     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            android.content.res.Resources r1 = r1.getResourcesForApplication(r2)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            r8.iconPackres = r1     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            android.content.res.Resources r1 = r8.iconPackres     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            java.lang.String r2 = "drawable"
            java.lang.String r3 = "xml"
            java.lang.String r4 = r8.mPackageName     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            int r1 = r1.getIdentifier(r2, r3, r4)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            r2 = 0
            r3 = 1
            if (r1 <= 0) goto L2f
            android.content.res.Resources r4 = r8.iconPackres     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            android.content.res.XmlResourceParser r1 = r4.getXml(r1)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            r4 = r1
            goto L57
        L2f:
            android.content.res.Resources r1 = r8.iconPackres     // Catch: java.io.IOException -> L4e org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            android.content.res.AssetManager r1 = r1.getAssets()     // Catch: java.io.IOException -> L4e org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            java.lang.String r4 = "drawable.xml"
            java.io.InputStream r1 = r1.open(r4)     // Catch: java.io.IOException -> L4e org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            org.xmlpull.v1.XmlPullParserFactory r4 = org.xmlpull.v1.XmlPullParserFactory.newInstance()     // Catch: java.io.IOException -> L4e org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            r4.setNamespaceAware(r3)     // Catch: java.io.IOException -> L4e org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            org.xmlpull.v1.XmlPullParser r4 = r4.newPullParser()     // Catch: java.io.IOException -> L4e org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            java.lang.String r5 = "utf-8"
            r4.setInput(r1, r5)     // Catch: java.io.IOException -> L4c org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            goto L57
        L4c:
            r1 = move-exception
            goto L50
        L4e:
            r1 = move-exception
            r4 = r2
        L50:
            java.lang.String r5 = com.evie.common.iconpack.IconPackFilter.TAG     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            java.lang.String r6 = "No drawable.xml file"
            android.util.Log.d(r5, r6, r1)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
        L57:
            if (r4 == 0) goto L93
            int r1 = r4.getEventType()     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
        L5d:
            if (r1 == r3) goto L93
            r5 = 2
            if (r1 != r5) goto L8e
            java.lang.String r1 = r4.getName()     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            java.lang.String r5 = "item"
            boolean r1 = r1.equals(r5)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            if (r1 == 0) goto L8e
            r1 = 0
            r5 = r2
        L70:
            int r6 = r4.getAttributeCount()     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            if (r1 >= r6) goto L89
            java.lang.String r6 = r4.getAttributeName(r1)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            java.lang.String r7 = "drawable"
            boolean r6 = r6.equals(r7)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            if (r6 == 0) goto L86
            java.lang.String r5 = r4.getAttributeValue(r1)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
        L86:
            int r1 = r1 + 1
            goto L70
        L89:
            java.util.List<java.lang.String> r1 = r8.mDrawableList     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            r1.add(r5)     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
        L8e:
            int r1 = r4.next()     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            goto L5d
        L93:
            r8.mDrawableListLoaded = r3     // Catch: java.io.IOException -> L96 org.xmlpull.v1.XmlPullParserException -> L9f android.content.pm.PackageManager.NameNotFoundException -> La8 java.lang.Throwable -> Lb2
            goto Lb0
        L96:
            r1 = move-exception
            java.lang.String r2 = com.evie.common.iconpack.IconPackFilter.TAG     // Catch: java.lang.Throwable -> Lb2
            java.lang.String r3 = "IOException during loading of drawable.xml"
            android.util.Log.e(r2, r3, r1)     // Catch: java.lang.Throwable -> Lb2
            goto Lb0
        L9f:
            r1 = move-exception
            java.lang.String r2 = com.evie.common.iconpack.IconPackFilter.TAG     // Catch: java.lang.Throwable -> Lb2
            java.lang.String r3 = "Cannot parse icon pack drawable.xml"
            android.util.Log.d(r2, r3, r1)     // Catch: java.lang.Throwable -> Lb2
            goto Lb0
        La8:
            r1 = move-exception
            java.lang.String r2 = com.evie.common.iconpack.IconPackFilter.TAG     // Catch: java.lang.Throwable -> Lb2
            java.lang.String r3 = "Cannot load icon pack"
            android.util.Log.d(r2, r3, r1)     // Catch: java.lang.Throwable -> Lb2
        Lb0:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Lb2
            return
        Lb2:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Lb2
            throw r1
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.evie.common.iconpack.IconPackFilter.loadDrawableList():void");
    }

    public boolean isDrawableListVerified() {
        return this.mDrawableListVerified;
    }

    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    public void verifyDrawableList() {
        synchronized (this.mDrawableList) {
            if (this.mDrawableListLoaded) {
                if (this.mDrawableListVerified) {
                    return;
                }
                Iterator<String> it = this.mDrawableList.iterator();
                while (it.hasNext()) {
                    String next = it.next();
                    if (TextUtils.isEmpty(next) || this.iconPackres.getIdentifier(next, "drawable", this.mPackageName) == 0) {
                        it.remove();
                    }
                }
                this.mDrawableListVerified = true;
            }
        }
    }

    public List<String> getDrawableList() {
        if (!this.mDrawableListLoaded) {
            synchronized (this.mDrawableList) {
                loadDrawableList();
            }
        }
        return Collections.unmodifiableList(this.mDrawableList);
    }

    private Bitmap loadBitmap(String str) {
        int identifier = this.iconPackres.getIdentifier(str, "drawable", this.mPackageName);
        if (identifier <= 0) {
            return null;
        }
        Drawable drawable = this.iconPackres.getDrawable(identifier);
        if (drawable instanceof BitmapDrawable) {
            return ((BitmapDrawable) drawable).getBitmap();
        }
        return null;
    }

    public Drawable loadDrawable(String str) {
        int identifier = this.iconPackres.getIdentifier(str, "drawable", this.mPackageName);
        if (identifier > 0) {
            return this.iconPackres.getDrawable(identifier);
        }
        return null;
    }

    public boolean isCalendarApp(String str, String str2) {
        if (str == null || str2 == null) {
            return false;
        }
        return this.mCalendarPrefixes.containsKey(new ComponentName(str, str2).toString());
    }

    public Bitmap getIconForPackage(String str, String str2, Bitmap bitmap, int i) {
        int indexOf;
        int indexOf2;
        if (!this.mAppFilterLoaded) {
            load();
        }
        if (!this.mAppFilterLoaded) {
            return bitmap;
        }
        String str3 = "";
        if (str != null) {
            if (str2 == null) {
                PackageManager packageManager = this.mContext.getPackageManager();
                if (packageManager.getLaunchIntentForPackage(str) != null) {
                    str3 = packageManager.getLaunchIntentForPackage(str).getComponent().toString();
                }
            } else {
                str3 = new ComponentName(str, str2).toString();
            }
        }
        String str4 = this.mAppFilterDrawables.get(str3);
        if (this.mCalendarPrefixes.containsKey(str3)) {
            str4 = String.format("%s%d", this.mCalendarPrefixes.get(str3), Integer.valueOf(Calendar.getInstance().get(5)));
        }
        Bitmap bitmap2 = null;
        if (str4 != null) {
            bitmap2 = loadBitmap(str4);
        } else if (str3 != null && (indexOf2 = str3.indexOf("}", (indexOf = str3.indexOf("{") + 1))) > indexOf) {
            String replace = str3.substring(indexOf, indexOf2).toLowerCase(Locale.getDefault()).replace(".", EventsFilesManager.ROLL_OVER_FILE_NAME_SEPARATOR).replace("/", EventsFilesManager.ROLL_OVER_FILE_NAME_SEPARATOR);
            if (this.iconPackres.getIdentifier(replace, "drawable", this.mPackageName) > 0) {
                bitmap2 = loadBitmap(replace);
            }
        }
        if (bitmap2 == null) {
            bitmap2 = generateBitmap(str3, bitmap);
        }
        return BitmapUtil.createIconBitmap(bitmap2, this.mContext, i);
    }

    private Bitmap generateBitmap(String str, Bitmap bitmap) {
        if (bitmap == null) {
            return null;
        }
        if (this.mBackImages.size() == 0) {
            return bitmap;
        }
        Bitmap bitmap2 = this.mBackImages.get(Math.abs(str.hashCode()) % this.mBackImages.size());
        int width = bitmap2.getWidth();
        int height = bitmap2.getHeight();
        Bitmap createBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(createBitmap);
        canvas.drawBitmap(bitmap2, 0.0f, 0.0f, (Paint) null);
        Rect rect = new Rect(0, 0, bitmap.getWidth(), bitmap.getHeight());
        Rect rect2 = new Rect(0, 0, Math.round(width * this.mFactor), Math.round(height * this.mFactor));
        rect2.offset((width - rect2.width()) / 2, (height - rect2.height()) / 2);
        if (this.mMaskImage != null) {
            Bitmap createBitmap2 = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas2 = new Canvas(createBitmap2);
            Paint paint = new Paint(1);
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
            Rect rect3 = new Rect(0, 0, this.mMaskImage.getWidth(), this.mMaskImage.getHeight());
            Rect rect4 = new Rect(0, 0, width, height);
            canvas2.drawBitmap(bitmap, rect, rect2, (Paint) null);
            canvas2.drawBitmap(this.mMaskImage, rect3, rect4, paint);
            canvas.drawBitmap(createBitmap2, 0.0f, 0.0f, (Paint) null);
            paint.setXfermode(null);
        } else {
            canvas.drawBitmap(bitmap, rect, rect2, (Paint) null);
        }
        Bitmap bitmap3 = this.mFrontImage;
        if (bitmap3 != null) {
            if (bitmap3.getWidth() > rect2.width() || this.mFrontImage.getHeight() > rect2.height()) {
                canvas.drawBitmap(this.mFrontImage, new Rect(0, 0, this.mFrontImage.getWidth(), this.mFrontImage.getHeight()), rect2, (Paint) null);
            } else {
                canvas.drawBitmap(this.mFrontImage, 0.0f, 0.0f, (Paint) null);
            }
        }
        IconPackShader iconPackShader = this.mShader;
        return iconPackShader != null ? iconPackShader.processBitmap(createBitmap) : createBitmap;
    }

    public String getPackageName() {
        return this.mPackageName;
    }

    public int getVersionCode() {
        return this.mVersionCode;
    }

    public void releaseMemory() {
        IconPackShader iconPackShader = this.mShader;
        if (iconPackShader != null) {
            iconPackShader.releaseRegisters();
        }
    }
}
