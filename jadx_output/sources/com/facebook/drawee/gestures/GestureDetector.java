package com.facebook.drawee.gestures;

import android.content.Context;
import android.view.ViewConfiguration;

/* loaded from: classes.dex */
public class GestureDetector {
    long mActionDownTime;
    float mActionDownX;
    float mActionDownY;
    ClickListener mClickListener;
    boolean mIsCapturingGesture;
    boolean mIsClickCandidate;
    final float mSingleTapSlopPx;

    public interface ClickListener {
        boolean onClick();
    }

    public GestureDetector(Context context) {
        this.mSingleTapSlopPx = ViewConfiguration.get(context).getScaledTouchSlop();
        init();
    }

    public static GestureDetector newInstance(Context context) {
        return new GestureDetector(context);
    }

    public void init() {
        this.mClickListener = null;
        reset();
    }

    public void reset() {
        this.mIsCapturingGesture = false;
        this.mIsClickCandidate = false;
    }

    public void setClickListener(ClickListener clickListener) {
        this.mClickListener = clickListener;
    }

    public boolean isCapturingGesture() {
        return this.mIsCapturingGesture;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:23:0x0090, code lost:
    
        return true;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public boolean onTouchEvent(android.view.MotionEvent r8) {
        /*
            r7 = this;
            int r0 = r8.getAction()
            r1 = 1
            r2 = 0
            switch(r0) {
                case 0: goto L7a;
                case 1: goto L36;
                case 2: goto L11;
                case 3: goto Lb;
                default: goto L9;
            }
        L9:
            goto L90
        Lb:
            r7.mIsCapturingGesture = r2
            r7.mIsClickCandidate = r2
            goto L90
        L11:
            float r0 = r8.getX()
            float r3 = r7.mActionDownX
            float r0 = r0 - r3
            float r0 = java.lang.Math.abs(r0)
            float r3 = r7.mSingleTapSlopPx
            int r0 = (r0 > r3 ? 1 : (r0 == r3 ? 0 : -1))
            if (r0 > 0) goto L33
            float r8 = r8.getY()
            float r0 = r7.mActionDownY
            float r8 = r8 - r0
            float r8 = java.lang.Math.abs(r8)
            float r0 = r7.mSingleTapSlopPx
            int r8 = (r8 > r0 ? 1 : (r8 == r0 ? 0 : -1))
            if (r8 <= 0) goto L90
        L33:
            r7.mIsClickCandidate = r2
            goto L90
        L36:
            r7.mIsCapturingGesture = r2
            float r0 = r8.getX()
            float r3 = r7.mActionDownX
            float r0 = r0 - r3
            float r0 = java.lang.Math.abs(r0)
            float r3 = r7.mSingleTapSlopPx
            int r0 = (r0 > r3 ? 1 : (r0 == r3 ? 0 : -1))
            if (r0 > 0) goto L5a
            float r0 = r8.getY()
            float r3 = r7.mActionDownY
            float r0 = r0 - r3
            float r0 = java.lang.Math.abs(r0)
            float r3 = r7.mSingleTapSlopPx
            int r0 = (r0 > r3 ? 1 : (r0 == r3 ? 0 : -1))
            if (r0 <= 0) goto L5c
        L5a:
            r7.mIsClickCandidate = r2
        L5c:
            boolean r0 = r7.mIsClickCandidate
            if (r0 == 0) goto L77
            long r3 = r8.getEventTime()
            long r5 = r7.mActionDownTime
            long r3 = r3 - r5
            int r8 = android.view.ViewConfiguration.getLongPressTimeout()
            long r5 = (long) r8
            int r8 = (r3 > r5 ? 1 : (r3 == r5 ? 0 : -1))
            if (r8 > 0) goto L77
            com.facebook.drawee.gestures.GestureDetector$ClickListener r8 = r7.mClickListener
            if (r8 == 0) goto L77
            r8.onClick()
        L77:
            r7.mIsClickCandidate = r2
            goto L90
        L7a:
            r7.mIsCapturingGesture = r1
            r7.mIsClickCandidate = r1
            long r2 = r8.getEventTime()
            r7.mActionDownTime = r2
            float r0 = r8.getX()
            r7.mActionDownX = r0
            float r8 = r8.getY()
            r7.mActionDownY = r8
        L90:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.facebook.drawee.gestures.GestureDetector.onTouchEvent(android.view.MotionEvent):boolean");
    }
}
