package com.aol.mobile.sdk.renderer;

/* loaded from: classes.dex */
public final class AudioTrack {
    final String a;
    final a b;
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

    AudioTrack(a aVar, String str, String str2, boolean z) {
        this.b = aVar;
        this.a = str;
        this.title = str2;
        this.isSelected = z;
    }

    public AudioTrack withSelected(boolean z) {
        return new AudioTrack(this.b, this.a, this.title, z);
    }
}
