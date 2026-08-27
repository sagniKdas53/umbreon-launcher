package com.aol.mobile.sdk.renderer;

/* loaded from: classes.dex */
public final class n {
    public static double a(double d) {
        double degrees = ((Math.toDegrees(d) % 360.0d) + 360.0d) % 360.0d;
        return degrees >= 180.0d ? Math.toRadians(degrees - 360.0d) : Math.toRadians(degrees);
    }
}
