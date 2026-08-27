package com.google.android.gms.internal.measurement;

/* loaded from: classes.dex */
public final class zzzc implements Cloneable {
    private static final zzzd zzcff = new zzzd();
    private int mSize;
    private boolean zzcfg;
    private int[] zzcfh;
    private zzzd[] zzcfi;

    zzzc() {
        this(10);
    }

    private zzzc(int i) {
        this.zzcfg = false;
        int idealIntArraySize = idealIntArraySize(i);
        this.zzcfh = new int[idealIntArraySize];
        this.zzcfi = new zzzd[idealIntArraySize];
        this.mSize = 0;
    }

    final zzzd zzcb(int i) {
        int zzcd = zzcd(i);
        if (zzcd < 0) {
            return null;
        }
        zzzd[] zzzdVarArr = this.zzcfi;
        if (zzzdVarArr[zzcd] == zzcff) {
            return null;
        }
        return zzzdVarArr[zzcd];
    }

    final void zza(int i, zzzd zzzdVar) {
        int zzcd = zzcd(i);
        if (zzcd >= 0) {
            this.zzcfi[zzcd] = zzzdVar;
            return;
        }
        int i2 = zzcd ^ (-1);
        if (i2 < this.mSize) {
            zzzd[] zzzdVarArr = this.zzcfi;
            if (zzzdVarArr[i2] == zzcff) {
                this.zzcfh[i2] = i;
                zzzdVarArr[i2] = zzzdVar;
                return;
            }
        }
        int i3 = this.mSize;
        if (i3 >= this.zzcfh.length) {
            int idealIntArraySize = idealIntArraySize(i3 + 1);
            int[] iArr = new int[idealIntArraySize];
            zzzd[] zzzdVarArr2 = new zzzd[idealIntArraySize];
            int[] iArr2 = this.zzcfh;
            System.arraycopy(iArr2, 0, iArr, 0, iArr2.length);
            zzzd[] zzzdVarArr3 = this.zzcfi;
            System.arraycopy(zzzdVarArr3, 0, zzzdVarArr2, 0, zzzdVarArr3.length);
            this.zzcfh = iArr;
            this.zzcfi = zzzdVarArr2;
        }
        int i4 = this.mSize;
        if (i4 - i2 != 0) {
            int[] iArr3 = this.zzcfh;
            int i5 = i2 + 1;
            System.arraycopy(iArr3, i2, iArr3, i5, i4 - i2);
            zzzd[] zzzdVarArr4 = this.zzcfi;
            System.arraycopy(zzzdVarArr4, i2, zzzdVarArr4, i5, this.mSize - i2);
        }
        this.zzcfh[i2] = i;
        this.zzcfi[i2] = zzzdVar;
        this.mSize++;
    }

    final int size() {
        return this.mSize;
    }

    public final boolean isEmpty() {
        return this.mSize == 0;
    }

    final zzzd zzcc(int i) {
        return this.zzcfi[i];
    }

    public final boolean equals(Object obj) {
        boolean z;
        boolean z2;
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof zzzc)) {
            return false;
        }
        zzzc zzzcVar = (zzzc) obj;
        int i = this.mSize;
        if (i != zzzcVar.mSize) {
            return false;
        }
        int[] iArr = this.zzcfh;
        int[] iArr2 = zzzcVar.zzcfh;
        int i2 = 0;
        while (true) {
            if (i2 >= i) {
                z = true;
                break;
            }
            if (iArr[i2] != iArr2[i2]) {
                z = false;
                break;
            }
            i2++;
        }
        if (z) {
            zzzd[] zzzdVarArr = this.zzcfi;
            zzzd[] zzzdVarArr2 = zzzcVar.zzcfi;
            int i3 = this.mSize;
            int i4 = 0;
            while (true) {
                if (i4 >= i3) {
                    z2 = true;
                    break;
                }
                if (!zzzdVarArr[i4].equals(zzzdVarArr2[i4])) {
                    z2 = false;
                    break;
                }
                i4++;
            }
            if (z2) {
                return true;
            }
        }
        return false;
    }

    public final int hashCode() {
        int i = 17;
        for (int i2 = 0; i2 < this.mSize; i2++) {
            i = (((i * 31) + this.zzcfh[i2]) * 31) + this.zzcfi[i2].hashCode();
        }
        return i;
    }

    private static int idealIntArraySize(int i) {
        int i2 = i << 2;
        int i3 = 4;
        while (true) {
            if (i3 >= 32) {
                break;
            }
            int i4 = (1 << i3) - 12;
            if (i2 <= i4) {
                i2 = i4;
                break;
            }
            i3++;
        }
        return i2 / 4;
    }

    private final int zzcd(int i) {
        int i2 = this.mSize - 1;
        int i3 = 0;
        while (i3 <= i2) {
            int i4 = (i3 + i2) >>> 1;
            int i5 = this.zzcfh[i4];
            if (i5 < i) {
                i3 = i4 + 1;
            } else {
                if (i5 <= i) {
                    return i4;
                }
                i2 = i4 - 1;
            }
        }
        return i3 ^ (-1);
    }

    public final /* synthetic */ Object clone() throws CloneNotSupportedException {
        int i = this.mSize;
        zzzc zzzcVar = new zzzc(i);
        System.arraycopy(this.zzcfh, 0, zzzcVar.zzcfh, 0, i);
        for (int i2 = 0; i2 < i; i2++) {
            zzzd[] zzzdVarArr = this.zzcfi;
            if (zzzdVarArr[i2] != null) {
                zzzcVar.zzcfi[i2] = (zzzd) zzzdVarArr[i2].clone();
            }
        }
        zzzcVar.mSize = i;
        return zzzcVar;
    }
}
