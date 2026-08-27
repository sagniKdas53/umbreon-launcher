package com.aol.mobile.sdk.renderer;

/* loaded from: classes.dex */
public final class TextTrack {
    final a a;
    public final boolean isEmpty;
    public final boolean isSelected;
    public final String title;

    static final class a {
        final int a;
        final int b;
        final int c;

        a(int i, int i2, int i3) {
            this.a = i;
            this.b = i2;
            this.c = i3;
        }
    }

    TextTrack(a aVar, String str, boolean z) {
        this.a = aVar;
        this.title = str;
        this.isSelected = z;
        this.isEmpty = aVar.b == -1 && aVar.c == -1;
    }

    public TextTrack withSelected(boolean z) {
        return new TextTrack(this.a, this.title, z);
    }
}
