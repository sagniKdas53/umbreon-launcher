package com.aol.mobile.sdk.renderer.producer;

import android.content.Context;
import com.aol.mobile.sdk.annotations.PublicApi;
import com.aol.mobile.sdk.renderer.ExoFlatRenderer;
import com.aol.mobile.sdk.renderer.VideoRenderer;

@PublicApi
/* loaded from: classes.dex */
public final class FlatRendererProducer implements VideoRenderer.Producer {
    @Override // com.aol.mobile.sdk.renderer.VideoRenderer.Producer
    public VideoRenderer createRenderer(Context context) {
        return new ExoFlatRenderer(context);
    }
}
