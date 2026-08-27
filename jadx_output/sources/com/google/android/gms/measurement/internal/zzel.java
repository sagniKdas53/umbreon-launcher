package com.google.android.gms.measurement.internal;

import android.annotation.TargetApi;
import android.app.job.JobParameters;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import com.google.android.gms.common.internal.Preconditions;
import com.google.android.gms.measurement.internal.zzep;

/* loaded from: classes.dex */
public final class zzel<T extends Context & zzep> {
    private final T zzaby;

    public zzel(T t) {
        Preconditions.checkNotNull(t);
        this.zzaby = t;
    }

    public final void onCreate() {
        zzbt zza = zzbt.zza(this.zzaby, (zzak) null);
        zzap zzgo = zza.zzgo();
        zza.zzgr();
        zzgo.zzjl().zzbx("Local AppMeasurementService is starting up");
    }

    public final void onDestroy() {
        zzbt zza = zzbt.zza(this.zzaby, (zzak) null);
        zzap zzgo = zza.zzgo();
        zza.zzgr();
        zzgo.zzjl().zzbx("Local AppMeasurementService is shutting down");
    }

    public final int onStartCommand(final Intent intent, int i, final int i2) {
        zzbt zza = zzbt.zza(this.zzaby, (zzak) null);
        final zzap zzgo = zza.zzgo();
        if (intent == null) {
            zzgo.zzjg().zzbx("AppMeasurementService started with null intent");
            return 2;
        }
        String action = intent.getAction();
        zza.zzgr();
        zzgo.zzjl().zze("Local AppMeasurementService called. startId, action", Integer.valueOf(i2), action);
        if ("com.google.android.gms.measurement.UPLOAD".equals(action)) {
            zzb(new Runnable(this, i2, zzgo, intent) { // from class: com.google.android.gms.measurement.internal.zzem
                private final int zzacb;
                private final zzel zzasr;
                private final zzap zzass;
                private final Intent zzast;

                {
                    this.zzasr = this;
                    this.zzacb = i2;
                    this.zzass = zzgo;
                    this.zzast = intent;
                }

                @Override // java.lang.Runnable
                public final void run() {
                    this.zzasr.zza(this.zzacb, this.zzass, this.zzast);
                }
            });
        }
        return 2;
    }

    private final void zzb(Runnable runnable) {
        zzfa zzm = zzfa.zzm(this.zzaby);
        zzm.zzgn().zzc(new zzeo(this, zzm, runnable));
    }

    public final IBinder onBind(Intent intent) {
        if (intent == null) {
            zzgo().zzjd().zzbx("onBind called with null intent");
            return null;
        }
        String action = intent.getAction();
        if ("com.google.android.gms.measurement.START".equals(action)) {
            return new zzbv(zzfa.zzm(this.zzaby));
        }
        zzgo().zzjg().zzg("onBind received unknown action", action);
        return null;
    }

    public final boolean onUnbind(Intent intent) {
        if (intent == null) {
            zzgo().zzjd().zzbx("onUnbind called with null intent");
            return true;
        }
        zzgo().zzjl().zzg("onUnbind called for intent. action", intent.getAction());
        return true;
    }

    @TargetApi(24)
    public final boolean onStartJob(final JobParameters jobParameters) {
        zzbt zza = zzbt.zza(this.zzaby, (zzak) null);
        final zzap zzgo = zza.zzgo();
        String string = jobParameters.getExtras().getString("action");
        zza.zzgr();
        zzgo.zzjl().zzg("Local AppMeasurementJobService called. action", string);
        if (!"com.google.android.gms.measurement.UPLOAD".equals(string)) {
            return true;
        }
        zzb(new Runnable(this, zzgo, jobParameters) { // from class: com.google.android.gms.measurement.internal.zzen
            private final JobParameters zzace;
            private final zzel zzasr;
            private final zzap zzasu;

            {
                this.zzasr = this;
                this.zzasu = zzgo;
                this.zzace = jobParameters;
            }

            @Override // java.lang.Runnable
            public final void run() {
                this.zzasr.zza(this.zzasu, this.zzace);
            }
        });
        return true;
    }

    public final void onRebind(Intent intent) {
        if (intent == null) {
            zzgo().zzjd().zzbx("onRebind called with null intent");
        } else {
            zzgo().zzjl().zzg("onRebind called. action", intent.getAction());
        }
    }

    private final zzap zzgo() {
        return zzbt.zza(this.zzaby, (zzak) null).zzgo();
    }

    final /* synthetic */ void zza(zzap zzapVar, JobParameters jobParameters) {
        zzapVar.zzjl().zzbx("AppMeasurementJobService processed last upload request.");
        this.zzaby.zza(jobParameters, false);
    }

    final /* synthetic */ void zza(int i, zzap zzapVar, Intent intent) {
        if (this.zzaby.callServiceStopSelfResult(i)) {
            zzapVar.zzjl().zzg("Local AppMeasurementService processed last upload request. StartId", Integer.valueOf(i));
            zzgo().zzjl().zzbx("Completed wakeful intent.");
            this.zzaby.zzb(intent);
        }
    }
}
