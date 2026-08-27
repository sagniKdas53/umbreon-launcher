package com.aol.mobile.sdk.renderer;

import com.aol.mobile.sdk.renderer.viewmodel.VideoVM;

/* loaded from: classes.dex */
public final class l {
    private VideoVM.Callbacks a;
    private a b;
    private b c;

    static class a {
        final double a;
        final double b;

        a(double d, double d2) {
            this.a = d;
            this.b = d2;
        }
    }

    static class b {
        final double a;
        final double b;
        final double c;

        b(double d, double d2, double d3) {
            this.a = d;
            this.b = d2;
            this.c = d3;
        }
    }

    public void a(double d, double d2, double d3) {
        if (this.c == null) {
            a aVar = this.b;
            this.c = aVar == null ? new b(d, d2, d3) : new b(n.a(aVar.a + d), d2, n.a(this.b.b + d3));
        }
        if (this.a == null || this.b == null) {
            return;
        }
        this.b = new a(n.a(this.c.a - d), n.a(this.c.c - d3));
        this.a.onCameraDirectionChanged(this.b.a, this.b.b);
    }

    public void a(double d, double d2, boolean z) {
        a aVar;
        if (z) {
            this.c = null;
        }
        if (this.c != null && (aVar = this.b) != null) {
            this.c = new b(n.a(this.c.a + (d - aVar.a)), this.c.b, n.a(this.c.c + (d2 - this.b.b)));
        }
        this.b = new a(d, d2);
    }

    public void a(VideoVM.Callbacks callbacks) {
        if (this.a != callbacks) {
            this.a = callbacks;
        }
    }
}
