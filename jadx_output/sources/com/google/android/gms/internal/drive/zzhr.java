package com.google.android.gms.internal.drive;

import com.google.android.gms.common.data.BitmapTeleporter;
import com.google.android.gms.common.data.DataHolder;
import com.google.android.gms.drive.metadata.internal.zzm;
import java.util.Collection;

/* loaded from: classes.dex */
final class zzhr extends zzm<BitmapTeleporter> {
    zzhr(String str, Collection collection, Collection collection2, int i) {
        super(str, collection, collection2, 4400000);
    }

    @Override // com.google.android.gms.drive.metadata.zza
    protected final /* synthetic */ Object zzc(DataHolder dataHolder, int i, int i2) {
        throw new IllegalStateException("Thumbnail field is write only");
    }
}
