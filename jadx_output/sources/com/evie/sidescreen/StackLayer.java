package com.evie.sidescreen;

/* loaded from: classes.dex */
public interface StackLayer {
    boolean isRootLayer();

    boolean onBackPressed();

    void pop(boolean z);
}
