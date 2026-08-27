package com.google.android.gms.internal.measurement;

import com.google.android.gms.internal.measurement.zzza;
import java.io.IOException;

/* loaded from: classes.dex */
public abstract class zzza<M extends zzza<M>> extends zzzg {
    protected zzzc zzcfc;

    @Override // com.google.android.gms.internal.measurement.zzzg
    protected int zzf() {
        if (this.zzcfc == null) {
            return 0;
        }
        int i = 0;
        for (int i2 = 0; i2 < this.zzcfc.size(); i2++) {
            i += this.zzcfc.zzcc(i2).zzf();
        }
        return i;
    }

    @Override // com.google.android.gms.internal.measurement.zzzg
    public void zza(zzyy zzyyVar) throws IOException {
        if (this.zzcfc == null) {
            return;
        }
        for (int i = 0; i < this.zzcfc.size(); i++) {
            this.zzcfc.zzcc(i).zza(zzyyVar);
        }
    }

    protected final boolean zza(zzyx zzyxVar, int i) throws IOException {
        int position = zzyxVar.getPosition();
        if (!zzyxVar.zzao(i)) {
            return false;
        }
        int i2 = i >>> 3;
        zzzi zzziVar = new zzzi(i, zzyxVar.zzs(position, zzyxVar.getPosition() - position));
        zzzd zzzdVar = null;
        zzzc zzzcVar = this.zzcfc;
        if (zzzcVar == null) {
            this.zzcfc = new zzzc();
        } else {
            zzzdVar = zzzcVar.zzcb(i2);
        }
        if (zzzdVar == null) {
            zzzdVar = new zzzd();
            this.zzcfc.zza(i2, zzzdVar);
        }
        zzzdVar.zza(zzziVar);
        return true;
    }

    @Override // com.google.android.gms.internal.measurement.zzzg
    /* renamed from: zzyu */
    public final /* synthetic */ zzzg clone() throws CloneNotSupportedException {
        return (zzza) clone();
    }

    @Override // com.google.android.gms.internal.measurement.zzzg
    public /* synthetic */ Object clone() throws CloneNotSupportedException {
        zzza zzzaVar = (zzza) super.clone();
        zzze.zza(this, zzzaVar);
        return zzzaVar;
    }
}
