package com.voxel.launcher3;

import android.graphics.Rect;
import android.view.WindowInsets;

/* loaded from: classes.dex */
public interface Insettable {
    void setInsets(Rect rect);

    void setInsets(WindowInsets windowInsets);
}
