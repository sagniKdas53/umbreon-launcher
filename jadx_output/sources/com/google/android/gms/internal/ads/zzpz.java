package com.google.android.gms.internal.ads;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import com.google.android.gms.ads.formats.NativeAd;

@zzadh
/* loaded from: classes.dex */
public final class zzpz extends NativeAd.Image {
    private final Drawable mDrawable;
    private final Uri mUri;
    private final double zzbhv;
    private final zzpw zzbkm;

    /* JADX WARN: Can't wrap try/catch for region: R(13:0|1|(2:2|3)|(9:5|6|7|8|9|10|11|12|13)|22|6|7|8|9|10|11|12|13) */
    /* JADX WARN: Can't wrap try/catch for region: R(14:0|1|2|3|(9:5|6|7|8|9|10|11|12|13)|22|6|7|8|9|10|11|12|13) */
    /* JADX WARN: Code restructure failed: missing block: B:16:0x0036, code lost:
    
        r4 = move-exception;
     */
    /* JADX WARN: Code restructure failed: missing block: B:17:0x0037, code lost:
    
        com.google.android.gms.internal.ads.zzane.zzb("", r4);
     */
    /* JADX WARN: Code restructure failed: missing block: B:19:0x0025, code lost:
    
        r0 = move-exception;
     */
    /* JADX WARN: Code restructure failed: missing block: B:20:0x0026, code lost:
    
        com.google.android.gms.internal.ads.zzane.zzb("", r0);
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public zzpz(com.google.android.gms.internal.ads.zzpw r4) {
        /*
            r3 = this;
            r3.<init>()
            r3.zzbkm = r4
            r4 = 0
            com.google.android.gms.internal.ads.zzpw r0 = r3.zzbkm     // Catch: android.os.RemoteException -> L15
            com.google.android.gms.dynamic.IObjectWrapper r0 = r0.zzjy()     // Catch: android.os.RemoteException -> L15
            if (r0 == 0) goto L1b
            java.lang.Object r0 = com.google.android.gms.dynamic.ObjectWrapper.unwrap(r0)     // Catch: android.os.RemoteException -> L15
            android.graphics.drawable.Drawable r0 = (android.graphics.drawable.Drawable) r0     // Catch: android.os.RemoteException -> L15
            goto L1c
        L15:
            r0 = move-exception
            java.lang.String r1 = ""
            com.google.android.gms.internal.ads.zzane.zzb(r1, r0)
        L1b:
            r0 = r4
        L1c:
            r3.mDrawable = r0
            com.google.android.gms.internal.ads.zzpw r0 = r3.zzbkm     // Catch: android.os.RemoteException -> L25
            android.net.Uri r4 = r0.getUri()     // Catch: android.os.RemoteException -> L25
            goto L2b
        L25:
            r0 = move-exception
            java.lang.String r1 = ""
            com.google.android.gms.internal.ads.zzane.zzb(r1, r0)
        L2b:
            r3.mUri = r4
            r0 = 4607182418800017408(0x3ff0000000000000, double:1.0)
            com.google.android.gms.internal.ads.zzpw r4 = r3.zzbkm     // Catch: android.os.RemoteException -> L36
            double r0 = r4.getScale()     // Catch: android.os.RemoteException -> L36
            goto L3c
        L36:
            r4 = move-exception
            java.lang.String r2 = ""
            com.google.android.gms.internal.ads.zzane.zzb(r2, r4)
        L3c:
            r3.zzbhv = r0
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.google.android.gms.internal.ads.zzpz.<init>(com.google.android.gms.internal.ads.zzpw):void");
    }

    @Override // com.google.android.gms.ads.formats.NativeAd.Image
    public final Drawable getDrawable() {
        return this.mDrawable;
    }

    @Override // com.google.android.gms.ads.formats.NativeAd.Image
    public final double getScale() {
        return this.zzbhv;
    }

    @Override // com.google.android.gms.ads.formats.NativeAd.Image
    public final Uri getUri() {
        return this.mUri;
    }
}
