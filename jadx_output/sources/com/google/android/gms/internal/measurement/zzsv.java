package com.google.android.gms.internal.measurement;

import android.net.Uri;

/* loaded from: classes.dex */
public final class zzsv {
    private final String zzbrm;
    private final Uri zzbrn;
    private final String zzbro;
    private final String zzbrp;
    private final boolean zzbrq;
    private final boolean zzbrr;
    private final boolean zzbrs;

    public zzsv(Uri uri) {
        this(null, uri, "", "", false, false, false);
    }

    private zzsv(String str, Uri uri, String str2, String str3, boolean z, boolean z2, boolean z3) {
        this.zzbrm = null;
        this.zzbrn = uri;
        this.zzbro = str2;
        this.zzbrp = str3;
        this.zzbrq = false;
        this.zzbrr = false;
        this.zzbrs = false;
    }

    public final zzsl<Long> zze(String str, long j) {
        zzsl<Long> zza;
        zza = zzsl.zza(this, str, j);
        return zza;
    }

    public final zzsl<Boolean> zzf(String str, boolean z) {
        zzsl<Boolean> zza;
        zza = zzsl.zza(this, str, z);
        return zza;
    }

    public final zzsl<Integer> zzd(String str, int i) {
        zzsl<Integer> zza;
        zza = zzsl.zza(this, str, i);
        return zza;
    }

    public final zzsl<Double> zzb(String str, double d) {
        zzsl<Double> zza;
        zza = zzsl.zza(this, str, d);
        return zza;
    }

    public final zzsl<String> zzx(String str, String str2) {
        zzsl<String> zza;
        zza = zzsl.zza(this, str, str2);
        return zza;
    }
}
