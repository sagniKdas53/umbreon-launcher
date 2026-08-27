package com.aol.mobile.sdk.controls;

import com.aol.mobile.sdk.controls.view.ContentControlsView;

/* loaded from: classes.dex */
public final class c {
    private final ContentControlsView a;
    private final a c = new b() { // from class: com.aol.mobile.sdk.controls.c.1
        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void a() {
            c.this.a.startTimer();
            c.this.a.show();
            c cVar = c.this;
            cVar.b = cVar.d;
        }

        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void b() {
            c.this.a.cancelTimer();
            c.this.a.hide();
            c cVar = c.this;
            cVar.b = cVar.f;
        }
    };
    private final a d = new b() { // from class: com.aol.mobile.sdk.controls.c.2
        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void b() {
            c.this.a.cancelTimer();
            c.this.a.hide();
            c cVar = c.this;
            cVar.b = cVar.e;
        }

        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void c() {
            c.this.a.cancelTimer();
            c.this.a.show();
            c cVar = c.this;
            cVar.b = cVar.c;
        }

        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void d() {
            c.this.a.hide();
            c cVar = c.this;
            cVar.b = cVar.e;
        }

        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void e() {
            c.this.a.cancelTimer();
            c.this.a.startTimer();
        }
    };
    private final a e = new b() { // from class: com.aol.mobile.sdk.controls.c.3
        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void b() {
            c.this.a.startTimer();
            c.this.a.show();
            c cVar = c.this;
            cVar.b = cVar.d;
        }

        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void c() {
            c.this.a.cancelTimer();
            c.this.a.show();
            c cVar = c.this;
            cVar.b = cVar.c;
        }
    };
    private final a f = new b() { // from class: com.aol.mobile.sdk.controls.c.4
        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void a() {
            c.this.a.startTimer();
            c.this.a.show();
            c cVar = c.this;
            cVar.b = cVar.d;
        }

        @Override // com.aol.mobile.sdk.controls.c.b, com.aol.mobile.sdk.controls.c.a
        public void b() {
            c.this.a.cancelTimer();
            c.this.a.show();
            c cVar = c.this;
            cVar.b = cVar.c;
        }
    };
    private a b = this.c;

    interface a {
        void a();

        void b();

        void c();

        void d();

        void e();
    }

    class b implements a {
        private b() {
        }

        @Override // com.aol.mobile.sdk.controls.c.a
        public void a() {
        }

        @Override // com.aol.mobile.sdk.controls.c.a
        public void b() {
        }

        @Override // com.aol.mobile.sdk.controls.c.a
        public void c() {
        }

        @Override // com.aol.mobile.sdk.controls.c.a
        public void d() {
        }

        @Override // com.aol.mobile.sdk.controls.c.a
        public void e() {
        }
    }

    public c(ContentControlsView contentControlsView) {
        this.a = contentControlsView;
    }

    public void a() {
        this.b.a();
    }

    public void b() {
        this.b.c();
    }

    public void c() {
        this.b.b();
    }

    public void d() {
        this.b.d();
    }

    public void e() {
        this.b.e();
    }
}
