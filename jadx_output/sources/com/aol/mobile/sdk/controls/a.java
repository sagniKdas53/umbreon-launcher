package com.aol.mobile.sdk.controls;

import android.os.Handler;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public final class a {
    private final Handler a;
    private final HashMap<Runnable, Long> b = new HashMap<>();

    public a(Handler handler) {
        this.a = handler;
    }

    public void a() {
        for (Map.Entry<Runnable, Long> entry : this.b.entrySet()) {
            this.a.postDelayed(entry.getKey(), entry.getValue().longValue());
        }
    }

    public void a(long j, Runnable runnable) {
        this.b.put(runnable, Long.valueOf(j));
    }

    public void b() {
        if (this.b.isEmpty()) {
            return;
        }
        Iterator<Runnable> it = this.b.keySet().iterator();
        while (it.hasNext()) {
            this.a.removeCallbacks(it.next());
        }
        this.b.clear();
    }
}
