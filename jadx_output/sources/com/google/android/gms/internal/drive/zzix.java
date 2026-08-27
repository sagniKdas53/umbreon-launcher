package com.google.android.gms.internal.drive;

import java.io.IOException;

/* loaded from: classes.dex */
public abstract class zzix {
    protected volatile int zznf = -1;

    public static final byte[] zza(zzix zzixVar) {
        int zzaq = zzixVar.zzaq();
        zzixVar.zznf = zzaq;
        byte[] bArr = new byte[zzaq];
        try {
            zzip zzb = zzip.zzb(bArr, 0, bArr.length);
            zzixVar.zza(zzb);
            zzb.zzbh();
            return bArr;
        } catch (IOException e) {
            throw new RuntimeException("Serializing to a byte array threw an IOException (should never happen).", e);
        }
    }

    public String toString() {
        return zziy.zzb(this);
    }

    public void zza(zzip zzipVar) throws IOException {
    }

    protected int zzaq() {
        return 0;
    }

    @Override // 
    /* renamed from: zzbi, reason: merged with bridge method [inline-methods] */
    public zzix clone() throws CloneNotSupportedException {
        return (zzix) super.clone();
    }
}
