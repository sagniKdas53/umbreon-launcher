package com.voxel.simplesearchlauncher.utils;

import android.os.Trace;

/* loaded from: classes2.dex */
public class MaterialColorMapUtils {
    private static final int[] PRIMARY_COLORS = {-2407369, -1499549, -6543440, -10011977, -12627531, -12417548, -16540699, -16738393, -16738680, -15753896, -9920712, -1086464, -43230, -9079435, -10453621};
    private static final int[] SECONDARY_COLORS = {-3851991, -4056997, -8708190, -11457112, -13615201, -13408298, -16615491, -16752540, -16746133, -16023485, -13407970, -1683200, -1684967, -12434878, -12232092};

    public static class MaterialPalette {
        public final int mPrimaryColor;
        public final int mSecondaryColor;

        public MaterialPalette(int i, int i2) {
            this.mPrimaryColor = i;
            this.mSecondaryColor = i2;
        }
    }

    public static MaterialPalette calculatePrimaryAndSecondaryColor(int i, boolean z) {
        if (z) {
            Trace.beginSection("calculatePrimaryAndSecondaryColor");
        }
        float hue = hue(i);
        float f = Float.MAX_VALUE;
        int i2 = 0;
        int i3 = 0;
        while (true) {
            int[] iArr = PRIMARY_COLORS;
            if (i2 >= iArr.length) {
                break;
            }
            float abs = Math.abs(hue(iArr[i2]) - hue);
            if (abs < f) {
                i3 = i2;
                f = abs;
            }
            i2++;
        }
        if (z) {
            Trace.endSection();
        }
        return new MaterialPalette(PRIMARY_COLORS[i3], SECONDARY_COLORS[i3]);
    }

    public static float hue(int i) {
        int i2 = (i >> 16) & 255;
        int i3 = (i >> 8) & 255;
        int i4 = i & 255;
        int max = Math.max(i4, Math.max(i2, i3));
        int min = Math.min(i4, Math.min(i2, i3));
        if (max == min) {
            return 0.0f;
        }
        float f = max - min;
        float f2 = (max - i2) / f;
        float f3 = (max - i3) / f;
        float f4 = (max - i4) / f;
        float f5 = (i2 == max ? f4 - f3 : i3 == max ? (f2 + 2.0f) - f4 : (f3 + 4.0f) - f2) / 6.0f;
        return f5 < 0.0f ? f5 + 1.0f : f5;
    }

    public static int getPrimaryColor(int i) {
        return PRIMARY_COLORS[Math.abs(i) % PRIMARY_COLORS.length];
    }

    public static int getSecondaryColor(int i) {
        return SECONDARY_COLORS[Math.abs(i) % SECONDARY_COLORS.length];
    }
}
