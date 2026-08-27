package com.aol.mobile.sdk.controls;

import android.view.View;
import android.view.ViewDebug;

/* loaded from: classes.dex */
public final class d<T extends View> {
    public final T a;
    private a b;

    public interface a {
    }

    public d(T t) {
        this.a = t;
    }

    @ViewDebug.ExportedProperty(mapping = {@ViewDebug.IntToString(from = 0, to = "VISIBLE"), @ViewDebug.IntToString(from = 4, to = "INVISIBLE"), @ViewDebug.IntToString(from = 8, to = "GONE")})
    public int a() {
        return this.a.getVisibility();
    }

    public void a(View.OnClickListener onClickListener) {
        this.a.setOnClickListener(onClickListener);
    }

    public void a(a aVar) {
        this.b = aVar;
    }
}
