package com.aol.mobile.sdk.controls;

import android.widget.ImageView;
import com.aol.mobile.sdk.annotations.PublicApi;

@PublicApi
/* loaded from: classes.dex */
public interface ImageLoader {
    void cancelLoad(ImageView imageView);

    void load(String str, ImageView imageView);
}
