package com.evie.jigsaw.services.images;

import android.net.Uri;
import com.evie.jigsaw.services.images.models.Image;

/* loaded from: classes.dex */
public class DelegatingImageResolver implements ImageResolver {
    private final ImageResolver[] mResolvers;

    public DelegatingImageResolver(ImageResolver... imageResolverArr) {
        this.mResolvers = imageResolverArr;
    }

    @Override // com.evie.jigsaw.services.images.ImageResolver
    public Uri resolve(Image image, int i) {
        for (ImageResolver imageResolver : this.mResolvers) {
            Uri resolve = imageResolver.resolve(image, i);
            if (resolve != null) {
                return resolve;
            }
        }
        return null;
    }
}
