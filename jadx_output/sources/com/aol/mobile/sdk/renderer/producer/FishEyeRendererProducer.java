package com.aol.mobile.sdk.renderer.producer;

import android.content.Context;
import com.aol.mobile.sdk.annotations.PublicApi;
import com.aol.mobile.sdk.renderer.ExoFishEyeRenderer;
import com.aol.mobile.sdk.renderer.VideoRenderer;

@PublicApi
/* loaded from: classes.dex */
public class FishEyeRendererProducer implements VideoRenderer.Producer {
    @Override // com.aol.mobile.sdk.renderer.VideoRenderer.Producer
    public VideoRenderer createRenderer(Context context) {
        return new ExoFishEyeRenderer(context);
    }
}
