package com.aol.mobile.sdk.renderer;

import android.opengl.GLES20;

/* loaded from: classes.dex */
public final class g {
    private final int d;
    private final int e;
    private final int f;
    private final int g;
    private final int b = a(35633, "uniform mat4 uMVPMatrix;\nuniform mat4 uTextureMatrix;\nattribute vec4 aPosition;\nattribute vec4 aTextureCoord;\nvarying vec2 vTextureCoord;\n\nvoid main() {\n    gl_Position = uMVPMatrix * aPosition;\n    vTextureCoord = (uTextureMatrix * aTextureCoord).xy;\n}\n");
    private final int c = a(35632, "#extension GL_OES_EGL_image_external : require\n\nprecision mediump float;\nvarying vec2 vTextureCoord;\nuniform samplerExternalOES sTexture;\n\nvoid main() {\n    vec4 color = texture2D(sTexture, vTextureCoord);\n    gl_FragColor = color;\n}\n");
    private final int a = GLES20.glCreateProgram();

    public g() {
        GLES20.glAttachShader(this.a, this.b);
        GLES20.glAttachShader(this.a, this.c);
        GLES20.glLinkProgram(this.a);
        GLES20.glUseProgram(this.a);
        this.d = GLES20.glGetAttribLocation(this.a, "aPosition");
        this.e = GLES20.glGetAttribLocation(this.a, "aTextureCoord");
        this.f = GLES20.glGetUniformLocation(this.a, "uTextureMatrix");
        this.g = GLES20.glGetUniformLocation(this.a, "uMVPMatrix");
    }

    private int a(int i, String str) {
        int glCreateShader = GLES20.glCreateShader(i);
        GLES20.glShaderSource(glCreateShader, str);
        GLES20.glCompileShader(glCreateShader);
        return glCreateShader;
    }

    public int a() {
        return this.d;
    }

    public int b() {
        return this.e;
    }

    public int c() {
        return this.f;
    }

    public int d() {
        return this.g;
    }

    public void e() {
        GLES20.glDetachShader(this.a, this.b);
        GLES20.glDetachShader(this.a, this.c);
        GLES20.glDeleteShader(this.b);
        GLES20.glDeleteShader(this.c);
        GLES20.glDeleteProgram(this.a);
    }
}
