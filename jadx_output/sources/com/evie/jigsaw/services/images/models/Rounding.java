package com.evie.jigsaw.services.images.models;

import com.evie.jigsaw.R;

/* loaded from: classes.dex */
public enum Rounding {
    circle(R.color.white, RoundingShape.CIRCLE),
    clear_circle(R.color.transparent, RoundingShape.CIRCLE),
    square(R.color.white, RoundingShape.SQUARE),
    clear_square(R.color.transparent, RoundingShape.SQUARE);

    private final int colorResource;
    private final RoundingShape shape;

    private enum RoundingShape {
        CIRCLE,
        SQUARE
    }

    Rounding(int i, RoundingShape roundingShape) {
        this.colorResource = i;
        this.shape = roundingShape;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:5:0x003c, code lost:
    
        return r0;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public com.facebook.drawee.generic.RoundingParams getParams(android.content.Context r4, int r5) {
        /*
            r3 = this;
            com.facebook.drawee.generic.RoundingParams r0 = new com.facebook.drawee.generic.RoundingParams
            r0.<init>()
            android.content.res.Resources r1 = r4.getResources()
            int r2 = r3.colorResource
            int r1 = r1.getColor(r2)
            r0.setBorderColor(r1)
            float r5 = (float) r5
            r1 = 1025758986(0x3d23d70a, float:0.04)
            float r5 = r5 * r1
            r0.setBorderWidth(r5)
            int[] r5 = com.evie.jigsaw.services.images.models.Rounding.AnonymousClass1.$SwitchMap$com$evie$jigsaw$services$images$models$Rounding$RoundingShape
            com.evie.jigsaw.services.images.models.Rounding$RoundingShape r1 = r3.shape
            int r1 = r1.ordinal()
            r5 = r5[r1]
            switch(r5) {
                case 1: goto L38;
                case 2: goto L29;
                default: goto L28;
            }
        L28:
            goto L3c
        L29:
            android.content.res.Resources r4 = r4.getResources()
            int r5 = com.evie.jigsaw.R.dimen.image_rounding_border_radius
            int r4 = r4.getDimensionPixelSize(r5)
            float r4 = (float) r4
            r0.setCornersRadius(r4)
            goto L3c
        L38:
            r4 = 1
            r0.setRoundAsCircle(r4)
        L3c:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.evie.jigsaw.services.images.models.Rounding.getParams(android.content.Context, int):com.facebook.drawee.generic.RoundingParams");
    }
}
