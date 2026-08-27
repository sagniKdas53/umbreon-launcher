package com.android.gallery3d.common;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.AsyncTask;
import android.util.Log;
import android.widget.Toast;
import com.voxel.launcher3.NycWallpaperUtils;
import com.voxel.launcher3.Utilities;
import is.shortcut.R;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

/* loaded from: classes.dex */
public class BitmapCropTask extends AsyncTask<Integer, Void, Boolean> {
    Context mContext;
    RectF mCropBounds;
    Bitmap mCroppedBitmap;
    String mInFilePath;
    byte[] mInImageBytes;
    int mInResId;
    Uri mInUri;
    boolean mNoCrop;
    OnBitmapCroppedHandler mOnBitmapCroppedHandler;
    OnEndCropHandler mOnEndCropHandler;
    int mOutHeight;
    int mOutWidth;
    Resources mResources;
    int mRotation;
    boolean mSaveCroppedBitmap;
    boolean mSetWallpaper;

    public interface OnBitmapCroppedHandler {
        void onBitmapCropped(byte[] bArr, Rect rect);
    }

    public interface OnEndCropHandler {
        void run(boolean z);
    }

    public BitmapCropTask(byte[] bArr, RectF rectF, int i, int i2, int i3, boolean z, boolean z2, OnEndCropHandler onEndCropHandler) {
        this.mInUri = null;
        this.mInResId = 0;
        this.mCropBounds = null;
        this.mInImageBytes = bArr;
        init(rectF, i, i2, i3, z, z2, onEndCropHandler);
    }

    public BitmapCropTask(Context context, Uri uri, RectF rectF, int i, int i2, int i3, boolean z, boolean z2, OnEndCropHandler onEndCropHandler) {
        this.mInUri = null;
        this.mInResId = 0;
        this.mCropBounds = null;
        this.mContext = context;
        this.mInUri = uri;
        init(rectF, i, i2, i3, z, z2, onEndCropHandler);
    }

    public BitmapCropTask(Context context, Resources resources, int i, RectF rectF, int i2, int i3, int i4, boolean z, boolean z2, OnEndCropHandler onEndCropHandler) {
        this.mInUri = null;
        this.mInResId = 0;
        this.mCropBounds = null;
        this.mContext = context;
        this.mInResId = i;
        this.mResources = resources;
        init(rectF, i2, i3, i4, z, z2, onEndCropHandler);
    }

    private void init(RectF rectF, int i, int i2, int i3, boolean z, boolean z2, OnEndCropHandler onEndCropHandler) {
        this.mCropBounds = rectF;
        this.mRotation = i;
        this.mOutWidth = i2;
        this.mOutHeight = i3;
        this.mSetWallpaper = z;
        this.mSaveCroppedBitmap = z2;
        this.mOnEndCropHandler = onEndCropHandler;
    }

    public void setOnBitmapCropped(OnBitmapCroppedHandler onBitmapCroppedHandler) {
        this.mOnBitmapCroppedHandler = onBitmapCroppedHandler;
    }

    public void setNoCrop(boolean z) {
        this.mNoCrop = z;
    }

    public void setOnEndRunnable(OnEndCropHandler onEndCropHandler) {
        this.mOnEndCropHandler = onEndCropHandler;
    }

    private InputStream regenerateInputStream() {
        if (this.mInUri == null && this.mInResId == 0 && this.mInFilePath == null && this.mInImageBytes == null) {
            Log.w("BitmapCropTask", "cannot read original file, no input URI, resource ID, or image byte array given");
            return null;
        }
        try {
            if (this.mInUri != null) {
                return new BufferedInputStream(this.mContext.getContentResolver().openInputStream(this.mInUri));
            }
            if (this.mInFilePath != null) {
                return this.mContext.openFileInput(this.mInFilePath);
            }
            if (this.mInImageBytes != null) {
                return new BufferedInputStream(new ByteArrayInputStream(this.mInImageBytes));
            }
            return new BufferedInputStream(this.mResources.openRawResource(this.mInResId));
        } catch (FileNotFoundException e) {
            Log.w("BitmapCropTask", "cannot read file: " + this.mInUri.toString(), e);
            return null;
        }
    }

    public Point getImageBounds() {
        InputStream regenerateInputStream = regenerateInputStream();
        if (regenerateInputStream != null) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(regenerateInputStream, null, options);
            Utils.closeSilently(regenerateInputStream);
            if (options.outWidth != 0 && options.outHeight != 0) {
                return new Point(options.outWidth, options.outHeight);
            }
        }
        return null;
    }

    public void setCropBounds(RectF rectF) {
        this.mCropBounds = rectF;
    }

    public Bitmap getCroppedBitmap() {
        return this.mCroppedBitmap;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:101:0x026d  */
    /* JADX WARN: Removed duplicated region for block: B:103:0x028a  */
    /* JADX WARN: Removed duplicated region for block: B:136:0x01c9  */
    /* JADX WARN: Removed duplicated region for block: B:74:0x01b8  */
    /* JADX WARN: Removed duplicated region for block: B:79:0x01cc  */
    /* JADX WARN: Type inference failed for: r12v0, types: [int] */
    /* JADX WARN: Type inference failed for: r12v1 */
    /* JADX WARN: Type inference failed for: r12v3, types: [java.io.Closeable] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public boolean cropBitmap(int r17) {
        /*
            Method dump skipped, instructions count: 966
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.gallery3d.common.BitmapCropTask.cropBitmap(int):boolean");
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // android.os.AsyncTask
    public Boolean doInBackground(Integer... numArr) {
        return Boolean.valueOf(cropBitmap(numArr.length == 0 ? 1 : numArr[0].intValue()));
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // android.os.AsyncTask
    public void onPostExecute(Boolean bool) {
        if (!bool.booleanValue()) {
            Toast.makeText(this.mContext, R.string.wallpaper_set_fail, 0).show();
        }
        OnEndCropHandler onEndCropHandler = this.mOnEndCropHandler;
        if (onEndCropHandler != null) {
            onEndCropHandler.run(bool.booleanValue());
        }
    }

    private void setWallpaper(InputStream inputStream, Rect rect, int i) throws IOException {
        if (!Utilities.ATLEAST_N) {
            WallpaperManager.getInstance(this.mContext.getApplicationContext()).setStream(inputStream);
        } else {
            NycWallpaperUtils.setStream(this.mContext, inputStream, rect, true, i);
        }
    }
}
