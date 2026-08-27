package com.voxel.simplesearchlauncher.popup;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.RectF;
import android.os.Handler;
import android.util.Property;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import is.shortcut.R;
import java.util.HashMap;

/* loaded from: classes2.dex */
public class SwipeHelper {
    private Callback mCallback;
    private boolean mCanCurrViewBeDimissed;
    private View mCurrView;
    private float mDensityScale;
    private boolean mDisableHwLayers;
    private boolean mDragging;
    private int mFalsingThreshold;
    private FlingAnimationUtils mFlingAnimationUtils;
    private float mInitialTouchPos;
    private LongPressListener mLongPressListener;
    private boolean mLongPressSent;
    private float mPagingTouchSlop;
    private float mPerpendicularInitialTouchPos;
    private boolean mSnappingChild;
    private int mSwipeDirection;
    private boolean mTouchAboveFalsingThreshold;
    private Runnable mWatchLongPress;
    private float SWIPE_ESCAPE_VELOCITY = 100.0f;
    private int DEFAULT_ESCAPE_ANIMATION_DURATION = 200;
    private int MAX_ESCAPE_ANIMATION_DURATION = 400;
    private int MAX_DISMISS_VELOCITY = 4000;
    private float mMinSwipeProgress = 0.0f;
    private float mMaxSwipeProgress = 1.0f;
    private float mTranslation = 0.0f;
    private final int[] mTmpPos = new int[2];
    private HashMap<View, Animator> mDismissPendingMap = new HashMap<>();
    private Handler mHandler = new Handler();
    private VelocityTracker mVelocityTracker = VelocityTracker.obtain();
    private long mLongPressTimeout = (long) (ViewConfiguration.getLongPressTimeout() * 1.5f);

    public interface Callback {
        boolean canChildBeDismissed(View view);

        View getChildAtPosition(MotionEvent motionEvent);

        float getFalsingThresholdFactor();

        boolean isAntiFalsingNeeded();

        void onBeginDrag(View view);

        void onChildDismissed(View view);

        void onChildSnappedBack(View view, float f);

        void onDragCancelled(View view);

        boolean updateSwipeProgress(View view, boolean z, float f);
    }

    public interface LongPressListener {
        boolean onLongPress(View view, int i, int i2);
    }

    protected boolean handleUpEvent(MotionEvent motionEvent, View view, float f, float f2) {
        return false;
    }

    public void onDownUpdate(View view) {
    }

    protected void onMoveUpdate(View view, float f, float f2) {
    }

    protected void prepareDismissAnimation(View view, Animator animator) {
    }

    protected void prepareSnapBackAnimation(View view, Animator animator) {
    }

    public SwipeHelper(int i, Callback callback, Context context) {
        this.mCallback = callback;
        this.mSwipeDirection = i;
        this.mDensityScale = context.getResources().getDisplayMetrics().density;
        this.mPagingTouchSlop = ViewConfiguration.get(context).getScaledPagingTouchSlop();
        this.mFalsingThreshold = context.getResources().getDimensionPixelSize(R.dimen.swipe_helper_falsing_threshold);
        this.mFlingAnimationUtils = new FlingAnimationUtils(context, getMaxEscapeAnimDuration() / 1000.0f);
    }

    public void setDisableHardwareLayers(boolean z) {
        this.mDisableHwLayers = z;
    }

    private float getPos(MotionEvent motionEvent) {
        return this.mSwipeDirection == 0 ? motionEvent.getX() : motionEvent.getY();
    }

    private float getPerpendicularPos(MotionEvent motionEvent) {
        return this.mSwipeDirection == 0 ? motionEvent.getY() : motionEvent.getX();
    }

    protected float getTranslation(View view) {
        return this.mSwipeDirection == 0 ? view.getTranslationX() : view.getTranslationY();
    }

    private float getVelocity(VelocityTracker velocityTracker) {
        return this.mSwipeDirection == 0 ? velocityTracker.getXVelocity() : velocityTracker.getYVelocity();
    }

    protected ObjectAnimator createTranslationAnimation(View view, float f) {
        return ObjectAnimator.ofFloat(view, (Property<View, Float>) (this.mSwipeDirection == 0 ? View.TRANSLATION_X : View.TRANSLATION_Y), f);
    }

    protected Animator getViewTranslationAnimator(View view, float f, ValueAnimator.AnimatorUpdateListener animatorUpdateListener) {
        ObjectAnimator createTranslationAnimation = createTranslationAnimation(view, f);
        if (animatorUpdateListener != null) {
            createTranslationAnimation.addUpdateListener(animatorUpdateListener);
        }
        return createTranslationAnimation;
    }

    protected void setTranslation(View view, float f) {
        if (view == null) {
            return;
        }
        if (this.mSwipeDirection == 0) {
            view.setTranslationX(f);
        } else {
            view.setTranslationY(f);
        }
    }

    protected float getSize(View view) {
        return this.mSwipeDirection == 0 ? view.getMeasuredWidth() : view.getMeasuredHeight();
    }

    private float getSwipeProgressForOffset(View view, float f) {
        return Math.min(Math.max(this.mMinSwipeProgress, Math.abs(f / getSize(view))), this.mMaxSwipeProgress);
    }

    private float getSwipeAlpha(float f) {
        return Math.min(0.0f, Math.max(1.0f, f / 0.5f));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSwipeProgressFromOffset(View view, boolean z) {
        updateSwipeProgressFromOffset(view, z, getTranslation(view));
    }

    private void updateSwipeProgressFromOffset(View view, boolean z, float f) {
        float swipeProgressForOffset = getSwipeProgressForOffset(view, f);
        if (!this.mCallback.updateSwipeProgress(view, z, swipeProgressForOffset) && z) {
            if (!this.mDisableHwLayers) {
                if (swipeProgressForOffset != 0.0f && swipeProgressForOffset != 1.0f) {
                    view.setLayerType(2, null);
                } else {
                    view.setLayerType(0, null);
                }
            }
            view.setAlpha(getSwipeAlpha(swipeProgressForOffset));
        }
        invalidateGlobalRegion(view);
    }

    public static void invalidateGlobalRegion(View view) {
        invalidateGlobalRegion(view, new RectF(view.getLeft(), view.getTop(), view.getRight(), view.getBottom()));
    }

    public static void invalidateGlobalRegion(View view, RectF rectF) {
        while (view.getParent() != null && (view.getParent() instanceof View)) {
            view = (View) view.getParent();
            view.getMatrix().mapRect(rectF);
            view.invalidate((int) Math.floor(rectF.left), (int) Math.floor(rectF.top), (int) Math.ceil(rectF.right), (int) Math.ceil(rectF.bottom));
        }
    }

    public void removeLongPressCallback() {
        Runnable runnable = this.mWatchLongPress;
        if (runnable != null) {
            this.mHandler.removeCallbacks(runnable);
            this.mWatchLongPress = null;
        }
    }

    public boolean onInterceptTouchEvent(final MotionEvent motionEvent) {
        switch (motionEvent.getAction()) {
            case 0:
                this.mTouchAboveFalsingThreshold = false;
                this.mDragging = false;
                this.mSnappingChild = false;
                this.mLongPressSent = false;
                this.mVelocityTracker.clear();
                this.mCurrView = this.mCallback.getChildAtPosition(motionEvent);
                View view = this.mCurrView;
                if (view != null) {
                    onDownUpdate(view);
                    this.mCanCurrViewBeDimissed = this.mCallback.canChildBeDismissed(this.mCurrView);
                    this.mVelocityTracker.addMovement(motionEvent);
                    this.mInitialTouchPos = getPos(motionEvent);
                    this.mPerpendicularInitialTouchPos = getPerpendicularPos(motionEvent);
                    this.mTranslation = getTranslation(this.mCurrView);
                    if (this.mLongPressListener != null) {
                        if (this.mWatchLongPress == null) {
                            this.mWatchLongPress = new Runnable() { // from class: com.voxel.simplesearchlauncher.popup.-$$Lambda$SwipeHelper$VQutKQTP-FHOuv7amW1vBhvF0ow
                                @Override // java.lang.Runnable
                                public final void run() {
                                    SwipeHelper.lambda$onInterceptTouchEvent$0(SwipeHelper.this, motionEvent);
                                }
                            };
                        }
                        this.mHandler.postDelayed(this.mWatchLongPress, this.mLongPressTimeout);
                        break;
                    }
                }
                break;
            case 1:
            case 3:
                boolean z = this.mDragging || this.mLongPressSent;
                this.mDragging = false;
                this.mCurrView = null;
                this.mLongPressSent = false;
                removeLongPressCallback();
                if (z) {
                    return true;
                }
                break;
            case 2:
                if (this.mCurrView != null && !this.mLongPressSent) {
                    this.mVelocityTracker.addMovement(motionEvent);
                    float pos = getPos(motionEvent);
                    float perpendicularPos = getPerpendicularPos(motionEvent);
                    float f = pos - this.mInitialTouchPos;
                    float f2 = perpendicularPos - this.mPerpendicularInitialTouchPos;
                    if (Math.abs(f) > this.mPagingTouchSlop && Math.abs(f) > Math.abs(f2)) {
                        this.mCallback.onBeginDrag(this.mCurrView);
                        this.mDragging = true;
                        this.mInitialTouchPos = getPos(motionEvent);
                        this.mTranslation = getTranslation(this.mCurrView);
                        removeLongPressCallback();
                        break;
                    }
                }
                break;
        }
        return this.mDragging || this.mLongPressSent;
    }

    public static /* synthetic */ void lambda$onInterceptTouchEvent$0(SwipeHelper swipeHelper, MotionEvent motionEvent) {
        View view = swipeHelper.mCurrView;
        if (view == null || swipeHelper.mLongPressSent) {
            return;
        }
        swipeHelper.mLongPressSent = true;
        view.sendAccessibilityEvent(2);
        swipeHelper.mCurrView.getLocationOnScreen(swipeHelper.mTmpPos);
        swipeHelper.mLongPressListener.onLongPress(swipeHelper.mCurrView, ((int) motionEvent.getRawX()) - swipeHelper.mTmpPos[0], ((int) motionEvent.getRawY()) - swipeHelper.mTmpPos[1]);
    }

    public void dismissChild(View view, float f, boolean z) {
        dismissChild(view, f, null, 0L, z, 0L, false);
    }

    public void dismissChild(final View view, float f, final Runnable runnable, long j, boolean z, long j2, boolean z2) {
        float f2;
        long j3;
        final boolean canChildBeDismissed = this.mCallback.canChildBeDismissed(view);
        boolean z3 = false;
        boolean z4 = view.getLayoutDirection() == 1;
        boolean z5 = f == 0.0f && (getTranslation(view) == 0.0f || z2) && this.mSwipeDirection == 1;
        boolean z6 = f == 0.0f && (getTranslation(view) == 0.0f || z2) && z4;
        if (f < 0.0f || (f == 0.0f && getTranslation(view) < 0.0f && !z2)) {
            z3 = true;
        }
        if (z3 || z6 || z5) {
            f2 = -getSize(view);
        } else {
            f2 = getSize(view);
        }
        if (j2 == 0) {
            long j4 = this.MAX_ESCAPE_ANIMATION_DURATION;
            if (f != 0.0f) {
                j3 = Math.min(j4, (int) ((Math.abs(f2 - getTranslation(view)) * 1000.0f) / Math.abs(f)));
            } else {
                j3 = this.DEFAULT_ESCAPE_ANIMATION_DURATION;
            }
        } else {
            j3 = j2;
        }
        if (!this.mDisableHwLayers) {
            view.setLayerType(2, null);
        }
        Animator viewTranslationAnimator = getViewTranslationAnimator(view, f2, new ValueAnimator.AnimatorUpdateListener() { // from class: com.voxel.simplesearchlauncher.popup.-$$Lambda$SwipeHelper$vEUSD_xf52GPZfki4rNf9XI62D8
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                SwipeHelper.this.onTranslationUpdate(view, ((Float) valueAnimator.getAnimatedValue()).floatValue(), canChildBeDismissed);
            }
        });
        if (viewTranslationAnimator == null) {
            return;
        }
        if (z) {
            viewTranslationAnimator.setInterpolator(Interpolators.FAST_OUT_LINEAR_IN);
            viewTranslationAnimator.setDuration(j3);
        } else {
            this.mFlingAnimationUtils.applyDismissing(viewTranslationAnimator, getTranslation(view), f2, f, getSize(view));
        }
        if (j > 0) {
            viewTranslationAnimator.setStartDelay(j);
        }
        viewTranslationAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.voxel.simplesearchlauncher.popup.SwipeHelper.1
            private boolean mCancelled;

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationCancel(Animator animator) {
                this.mCancelled = true;
            }

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                SwipeHelper.this.updateSwipeProgressFromOffset(view, canChildBeDismissed);
                SwipeHelper.this.mDismissPendingMap.remove(view);
                if (!this.mCancelled) {
                    SwipeHelper.this.mCallback.onChildDismissed(view);
                }
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
                if (SwipeHelper.this.mDisableHwLayers) {
                    return;
                }
                view.setLayerType(0, null);
            }
        });
        prepareDismissAnimation(view, viewTranslationAnimator);
        this.mDismissPendingMap.put(view, viewTranslationAnimator);
        viewTranslationAnimator.start();
    }

    public void snapChild(final View view, final float f, float f2) {
        final boolean canChildBeDismissed = this.mCallback.canChildBeDismissed(view);
        Animator viewTranslationAnimator = getViewTranslationAnimator(view, f, new ValueAnimator.AnimatorUpdateListener() { // from class: com.voxel.simplesearchlauncher.popup.-$$Lambda$SwipeHelper$yMt4j8Q74TNPncbPz2kNqStXLio
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                SwipeHelper.this.onTranslationUpdate(view, ((Float) valueAnimator.getAnimatedValue()).floatValue(), canChildBeDismissed);
            }
        });
        if (viewTranslationAnimator == null) {
            return;
        }
        viewTranslationAnimator.setDuration(150);
        viewTranslationAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.voxel.simplesearchlauncher.popup.SwipeHelper.2
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                SwipeHelper.this.mSnappingChild = false;
                SwipeHelper.this.updateSwipeProgressFromOffset(view, canChildBeDismissed);
                SwipeHelper.this.mCallback.onChildSnappedBack(view, f);
            }
        });
        prepareSnapBackAnimation(view, viewTranslationAnimator);
        this.mSnappingChild = true;
        viewTranslationAnimator.start();
    }

    public void onTranslationUpdate(View view, float f, boolean z) {
        updateSwipeProgressFromOffset(view, z, f);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:40:0x00d3, code lost:
    
        return true;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public boolean onTouchEvent(android.view.MotionEvent r8) {
        /*
            r7 = this;
            boolean r0 = r7.mLongPressSent
            r1 = 1
            if (r0 == 0) goto L6
            return r1
        L6:
            boolean r0 = r7.mDragging
            r2 = 0
            if (r0 != 0) goto L1b
            com.voxel.simplesearchlauncher.popup.SwipeHelper$Callback r0 = r7.mCallback
            android.view.View r0 = r0.getChildAtPosition(r8)
            if (r0 == 0) goto L17
            r7.onInterceptTouchEvent(r8)
            return r1
        L17:
            r7.removeLongPressCallback()
            return r2
        L1b:
            android.view.VelocityTracker r0 = r7.mVelocityTracker
            r0.addMovement(r8)
            int r0 = r8.getAction()
            r3 = 0
            switch(r0) {
                case 1: goto L8f;
                case 2: goto L2a;
                case 3: goto L8f;
                case 4: goto L2a;
                default: goto L28;
            }
        L28:
            goto Ld3
        L2a:
            android.view.View r0 = r7.mCurrView
            if (r0 == 0) goto Ld3
            float r8 = r7.getPos(r8)
            float r0 = r7.mInitialTouchPos
            float r8 = r8 - r0
            float r0 = java.lang.Math.abs(r8)
            int r2 = r7.getFalsingThreshold()
            float r2 = (float) r2
            int r2 = (r0 > r2 ? 1 : (r0 == r2 ? 0 : -1))
            if (r2 < 0) goto L44
            r7.mTouchAboveFalsingThreshold = r1
        L44:
            com.voxel.simplesearchlauncher.popup.SwipeHelper$Callback r2 = r7.mCallback
            android.view.View r4 = r7.mCurrView
            boolean r2 = r2.canChildBeDismissed(r4)
            if (r2 != 0) goto L77
            android.view.View r2 = r7.mCurrView
            float r2 = r7.getSize(r2)
            r4 = 1048576000(0x3e800000, float:0.25)
            float r4 = r4 * r2
            int r0 = (r0 > r2 ? 1 : (r0 == r2 ? 0 : -1))
            if (r0 < 0) goto L64
            int r8 = (r8 > r3 ? 1 : (r8 == r3 ? 0 : -1))
            if (r8 <= 0) goto L62
            r8 = r4
            goto L77
        L62:
            float r8 = -r4
            goto L77
        L64:
            float r8 = r8 / r2
            double r2 = (double) r8
            r5 = 4609753056924675352(0x3ff921fb54442d18, double:1.5707963267948966)
            java.lang.Double.isNaN(r2)
            double r2 = r2 * r5
            double r2 = java.lang.Math.sin(r2)
            float r8 = (float) r2
            float r8 = r8 * r4
        L77:
            android.view.View r0 = r7.mCurrView
            float r2 = r7.mTranslation
            float r2 = r2 + r8
            r7.setTranslation(r0, r2)
            android.view.View r0 = r7.mCurrView
            boolean r2 = r7.mCanCurrViewBeDimissed
            r7.updateSwipeProgressFromOffset(r0, r2)
            android.view.View r0 = r7.mCurrView
            float r2 = r7.mTranslation
            float r2 = r2 + r8
            r7.onMoveUpdate(r0, r2, r8)
            goto Ld3
        L8f:
            android.view.View r0 = r7.mCurrView
            if (r0 != 0) goto L94
            goto Ld3
        L94:
            android.view.VelocityTracker r0 = r7.mVelocityTracker
            r4 = 1000(0x3e8, float:1.401E-42)
            float r5 = r7.getMaxVelocity()
            r0.computeCurrentVelocity(r4, r5)
            android.view.VelocityTracker r0 = r7.mVelocityTracker
            float r0 = r7.getVelocity(r0)
            android.view.View r4 = r7.mCurrView
            float r5 = r7.getTranslation(r4)
            boolean r4 = r7.handleUpEvent(r8, r4, r0, r5)
            if (r4 != 0) goto Ld1
            boolean r8 = r7.isDismissGesture(r8)
            if (r8 == 0) goto Lc2
            android.view.View r8 = r7.mCurrView
            boolean r3 = r7.swipedFastEnough()
            r3 = r3 ^ r1
            r7.dismissChild(r8, r0, r3)
            goto Lce
        Lc2:
            com.voxel.simplesearchlauncher.popup.SwipeHelper$Callback r8 = r7.mCallback
            android.view.View r4 = r7.mCurrView
            r8.onDragCancelled(r4)
            android.view.View r8 = r7.mCurrView
            r7.snapChild(r8, r3, r0)
        Lce:
            r8 = 0
            r7.mCurrView = r8
        Ld1:
            r7.mDragging = r2
        Ld3:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.voxel.simplesearchlauncher.popup.SwipeHelper.onTouchEvent(android.view.MotionEvent):boolean");
    }

    private int getFalsingThreshold() {
        return (int) (this.mFalsingThreshold * this.mCallback.getFalsingThresholdFactor());
    }

    private float getMaxVelocity() {
        return this.MAX_DISMISS_VELOCITY * this.mDensityScale;
    }

    protected float getEscapeVelocity() {
        return getUnscaledEscapeVelocity() * this.mDensityScale;
    }

    protected float getUnscaledEscapeVelocity() {
        return this.SWIPE_ESCAPE_VELOCITY;
    }

    protected long getMaxEscapeAnimDuration() {
        return this.MAX_ESCAPE_ANIMATION_DURATION;
    }

    protected boolean swipedFarEnough() {
        double abs = Math.abs(getTranslation(this.mCurrView));
        double size = getSize(this.mCurrView);
        Double.isNaN(size);
        return abs > size * 0.4d;
    }

    protected boolean isDismissGesture(MotionEvent motionEvent) {
        if (this.mCallback.isAntiFalsingNeeded() && !this.mTouchAboveFalsingThreshold) {
            return false;
        }
        return (swipedFastEnough() || swipedFarEnough()) && motionEvent.getActionMasked() == 1 && this.mCallback.canChildBeDismissed(this.mCurrView);
    }

    protected boolean swipedFastEnough() {
        float velocity = getVelocity(this.mVelocityTracker);
        float translation = getTranslation(this.mCurrView);
        if (Math.abs(velocity) > getEscapeVelocity()) {
            if ((velocity > 0.0f) == (translation > 0.0f)) {
                return true;
            }
        }
        return false;
    }
}
