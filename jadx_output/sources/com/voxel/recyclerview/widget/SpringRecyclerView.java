package com.voxel.recyclerview.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.Interpolator;
import androidx.core.view.ViewCompat;
import com.voxel.recyclerview.widget.RecyclerView;

/* loaded from: classes.dex */
public class SpringRecyclerView extends RecyclerView {
    private int mBottom;
    private int mCurrentPositionX;
    private int mCurrentPositionY;
    private SpringPositionAdapterDataObserver mObserver;
    private float mOffsetYRemainder;
    private int mTop;

    public interface SpringItemPositioner {
        int getItemViewHeightForPosition(int i);

        boolean hasUniformViewHeight();
    }

    private class SpringPositionAdapterDataObserver extends RecyclerView.AdapterDataObserver {
        private SpringPositionAdapterDataObserver() {
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.AdapterDataObserver
        public void onChanged() {
            SpringRecyclerView.this.resetOverscrollPositions();
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.AdapterDataObserver
        public void onItemRangeChanged(int i, int i2) {
            onChanged();
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.AdapterDataObserver
        public void onItemRangeInserted(int i, int i2) {
            onChanged();
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.AdapterDataObserver
        public void onItemRangeRemoved(int i, int i2) {
            onChanged();
        }
    }

    public SpringRecyclerView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.mCurrentPositionX = 0;
        this.mCurrentPositionY = 0;
        this.mOffsetYRemainder = 0.0f;
        this.mTop = Integer.MIN_VALUE;
        this.mBottom = Integer.MAX_VALUE;
        this.mObserver = new SpringPositionAdapterDataObserver();
    }

    @Override // com.voxel.recyclerview.widget.RecyclerView
    protected RecyclerView.IViewFlinger createViewFlinger() {
        return new SpringViewFlinger();
    }

    private class SpringViewFlinger implements RecyclerView.IViewFlinger {
        private int mLastFlingX;
        private int mLastFlingY;
        private boolean mEatRunOnAnimationRequest = false;
        private boolean mReSchedulePostAnimationCallback = false;
        private SpringOverScroller mScroller = new SpringOverScroller();

        public SpringViewFlinger() {
        }

        @Override // java.lang.Runnable
        public void run() {
            int i;
            int i2;
            int i3;
            int i4;
            int i5;
            disableRunOnAnimationRequests();
            SpringRecyclerView.this.consumePendingUpdateOperations();
            SpringOverScroller springOverScroller = this.mScroller;
            RecyclerView.SmoothScroller smoothScroller = SpringRecyclerView.this.getLayoutManager().mSmoothScroller;
            int currX = springOverScroller.getCurrX();
            int currY = springOverScroller.getCurrY();
            int i6 = currX - this.mLastFlingX;
            int i7 = currY - this.mLastFlingY;
            this.mLastFlingX = currX;
            this.mLastFlingY = currY;
            if (SpringRecyclerView.this.getAdapter() != null) {
                SpringRecyclerView.this.eatRequestLayout();
                SpringRecyclerView springRecyclerView = SpringRecyclerView.this;
                springRecyclerView.mRunningLayoutOrScroll = true;
                if (i6 != 0) {
                    i = springRecyclerView.getLayoutManager().scrollHorizontallyBy(i6, SpringRecyclerView.this.mRecycler, SpringRecyclerView.this.mState);
                    i2 = i6 - i;
                } else {
                    i = 0;
                    i2 = 0;
                }
                if (i7 != 0) {
                    i3 = SpringRecyclerView.this.getLayoutManager().scrollVerticallyBy(i7, SpringRecyclerView.this.mRecycler, SpringRecyclerView.this.mState);
                    i4 = i7 - i3;
                } else {
                    i3 = 0;
                    i4 = 0;
                }
                if (SpringRecyclerView.this.supportsChangeAnimations()) {
                    int childCount = SpringRecyclerView.this.mChildHelper.getChildCount();
                    for (int i8 = 0; i8 < childCount; i8++) {
                        View childAt = SpringRecyclerView.this.mChildHelper.getChildAt(i8);
                        RecyclerView.ViewHolder childViewHolder = SpringRecyclerView.this.getChildViewHolder(childAt);
                        if (childViewHolder != null && childViewHolder.mShadowingHolder != null) {
                            View view = childViewHolder.mShadowingHolder.itemView;
                            int left = childAt.getLeft();
                            int top = childAt.getTop();
                            if (left != view.getLeft() || top != view.getTop()) {
                                view.layout(left, top, view.getWidth() + left, top + view.getHeight());
                            }
                        }
                    }
                }
                if (smoothScroller != null && !smoothScroller.isPendingInitialRun() && smoothScroller.isRunning()) {
                    int itemCount = SpringRecyclerView.this.mState.getItemCount();
                    if (itemCount == 0) {
                        smoothScroller.stop();
                    } else if (smoothScroller.getTargetPosition() >= itemCount) {
                        smoothScroller.setTargetPosition(itemCount - 1);
                        smoothScroller.onAnimation(i6 - i2, i7 - i4);
                    } else {
                        smoothScroller.onAnimation(i6 - i2, i7 - i4);
                    }
                }
                SpringRecyclerView springRecyclerView2 = SpringRecyclerView.this;
                springRecyclerView2.mRunningLayoutOrScroll = false;
                springRecyclerView2.resumeRequestLayout(false);
            } else {
                i = 0;
                i2 = 0;
                i3 = 0;
                i4 = 0;
            }
            if (!SpringRecyclerView.this.mItemDecorations.isEmpty()) {
                SpringRecyclerView.this.invalidate();
            }
            if (i2 != 0 || i4 != 0) {
                SpringRecyclerView.this.getLayoutManager().offsetChildrenVertical(-i4);
            }
            if (this.mScroller.isCoastingY() && SpringRecyclerView.this.calculateOverscrollY() != 0) {
                this.mScroller.springBack(0, SpringRecyclerView.this.getCurrentScrollPositionY(), 0, 0, SpringRecyclerView.this.mTop, SpringRecyclerView.this.mBottom);
            }
            if (i != 0 || i3 != 0 || i2 != 0 || i4 != 0) {
                SpringRecyclerView.this.notifyOnScrolled(i + i2, i3 + i4);
            }
            if (!SpringRecyclerView.this.awakenScrollBars()) {
                SpringRecyclerView.this.invalidate();
            }
            if (springOverScroller.isFinished()) {
                i5 = 0;
                SpringRecyclerView.this.setScrollState(0);
            } else {
                i5 = 0;
                postOnAnimation();
            }
            if (smoothScroller != null && smoothScroller.isPendingInitialRun()) {
                smoothScroller.onAnimation(i5, i5);
            }
            enableRunOnAnimationRequests();
        }

        private void disableRunOnAnimationRequests() {
            this.mReSchedulePostAnimationCallback = false;
            this.mEatRunOnAnimationRequest = true;
        }

        private void enableRunOnAnimationRequests() {
            this.mEatRunOnAnimationRequest = false;
            if (this.mReSchedulePostAnimationCallback) {
                postOnAnimation();
            }
        }

        public void postOnAnimation() {
            if (this.mEatRunOnAnimationRequest) {
                this.mReSchedulePostAnimationCallback = true;
            } else {
                SpringRecyclerView.this.removeCallbacks(this);
                ViewCompat.postOnAnimation(SpringRecyclerView.this, this);
            }
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.IViewFlinger
        public void fling(int i, int i2) {
            SpringRecyclerView.this.setScrollState(2);
            this.mLastFlingX = SpringRecyclerView.this.mCurrentPositionX;
            this.mLastFlingY = SpringRecyclerView.this.mCurrentPositionY;
            SpringRecyclerView springRecyclerView = SpringRecyclerView.this;
            float calculateDragOverscrollFactor = springRecyclerView.calculateDragOverscrollFactor(springRecyclerView.calculateOverscrollX());
            SpringRecyclerView springRecyclerView2 = SpringRecyclerView.this;
            this.mScroller.fling(this.mLastFlingX, this.mLastFlingY, i * calculateDragOverscrollFactor, i2 * springRecyclerView2.calculateDragOverscrollFactor(springRecyclerView2.calculateOverscrollY()));
            postOnAnimation();
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.IViewFlinger
        public void smoothScrollBy(int i, int i2) {
            smoothScrollBy(i, i2, 0, 0);
        }

        public void smoothScrollBy(int i, int i2, int i3, int i4) {
            smoothScrollBy(i, i2, 0, (Interpolator) null);
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.IViewFlinger
        public void smoothScrollBy(int i, int i2, int i3) {
            smoothScrollBy(i, i2, i3, (Interpolator) null);
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.IViewFlinger
        public void smoothScrollBy(int i, int i2, int i3, Interpolator interpolator) {
            SpringRecyclerView.this.setScrollState(2);
            this.mLastFlingX = SpringRecyclerView.this.mCurrentPositionX;
            this.mLastFlingY = SpringRecyclerView.this.mCurrentPositionY;
            SpringOverScroller springOverScroller = this.mScroller;
            int i4 = this.mLastFlingX;
            int i5 = this.mLastFlingY;
            springOverScroller.startScroll(i4, i5, i + i4, i2 + i5);
            postOnAnimation();
        }

        @Override // com.voxel.recyclerview.widget.RecyclerView.IViewFlinger
        public void stop() {
            SpringRecyclerView.this.removeCallbacks(this);
            this.mScroller.abortAnimation();
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:14:0x0063  */
    @Override // com.voxel.recyclerview.widget.RecyclerView
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    protected boolean scrollByInternal(int r19, int r20) {
        /*
            Method dump skipped, instructions count: 255
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.voxel.recyclerview.widget.SpringRecyclerView.scrollByInternal(int, int):boolean");
    }

    @Override // android.view.View
    protected boolean overScrollBy(int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8, boolean z) {
        int i9;
        boolean z2;
        int i10;
        boolean z3;
        computeHorizontalScrollRange();
        computeHorizontalScrollExtent();
        computeVerticalScrollRange();
        computeVerticalScrollExtent();
        int i11 = i3 + i;
        int i12 = i4 + i2;
        int i13 = (-i7) - 0;
        int i14 = i7 + i5 + 0;
        int i15 = (-i8) - 0;
        int i16 = i8 + i6 + 0;
        if (i11 > i14) {
            i9 = i11 - i14;
            z2 = true;
        } else if (i11 < i13) {
            i9 = i11 - i13;
            z2 = true;
        } else {
            i9 = 0;
            z2 = false;
        }
        if (i12 > i16) {
            i10 = i12 - i16;
            z3 = true;
        } else if (i12 < i15) {
            i10 = i12 - i15;
            z3 = true;
        } else {
            i10 = 0;
            z3 = false;
        }
        if (i9 != 0) {
            calculateDragOverscrollFactor(i9);
        }
        float calculateDragOverscrollFactor = i10 != 0 ? (calculateDragOverscrollFactor(i10) + calculateDragOverscrollFactor(i10 - i2)) / 2.0f : 1.0f;
        getScrollState();
        if (getScrollState() == 1 && z3) {
            offsetChildrenVertical(handleOffsetYRemainder(-(i2 * calculateDragOverscrollFactor)));
        }
        return z2 || z3;
    }

    private int handleOffsetYRemainder(float f) {
        this.mOffsetYRemainder += f % 1.0f;
        float f2 = this.mOffsetYRemainder;
        int i = ((int) f) + ((int) f2);
        this.mOffsetYRemainder = f2 - ((int) f2);
        return i;
    }

    @Override // com.voxel.recyclerview.widget.RecyclerView
    public boolean onIdleTouchUp() {
        int calculateOverscrollY = calculateOverscrollY();
        if (calculateOverscrollY == 0) {
            return false;
        }
        smoothScrollBy(0, -calculateOverscrollY);
        return true;
    }

    @Override // com.voxel.recyclerview.widget.RecyclerView
    public void offsetChildrenHorizontal(int i) {
        this.mCurrentPositionX -= i;
        super.offsetChildrenHorizontal(i);
    }

    @Override // com.voxel.recyclerview.widget.RecyclerView
    public void offsetChildrenVertical(int i) {
        this.mCurrentPositionY -= i;
        super.offsetChildrenVertical(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int calculateOverscrollX() {
        int i = this.mCurrentPositionX;
        if (i < 0) {
            return i;
        }
        int computeHorizontalScrollRange = computeHorizontalScrollRange() - computeHorizontalScrollExtent();
        int i2 = this.mCurrentPositionX;
        if (i2 > computeHorizontalScrollRange) {
            return i2 - computeHorizontalScrollRange;
        }
        return 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int calculateOverscrollY() {
        int i = this.mCurrentPositionY;
        int i2 = this.mTop;
        if (i < i2) {
            return i - i2;
        }
        int i3 = this.mBottom;
        if (i > i3) {
            return i - i3;
        }
        return 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public float calculateDragOverscrollFactor(int i) {
        if (i == 0) {
            return 1.0f;
        }
        return 80.0f / (Math.abs(i) + 80.0f);
    }

    public int getCurrentScrollPositionY() {
        return this.mCurrentPositionY;
    }

    public int getScrollTop() {
        return this.mTop;
    }

    public int getScrollBottom() {
        return this.mBottom;
    }

    public int getCurrentScrollPositionX() {
        return this.mCurrentPositionX;
    }

    public void resetOverscrollPositions() {
        int i;
        this.mTop = 0;
        if (getAdapter() != null && getAdapter().getItemCount() > 0) {
            SpringItemPositioner springItemPositioner = (SpringItemPositioner) getAdapter();
            if (springItemPositioner.hasUniformViewHeight()) {
                i = springItemPositioner.getItemViewHeightForPosition(0) * getAdapter().getItemCount();
            } else {
                int i2 = 0;
                for (int i3 = 0; i3 < getAdapter().getItemCount(); i3++) {
                    i2 += springItemPositioner.getItemViewHeightForPosition(i3);
                }
                i = i2;
            }
            this.mBottom = i - getHeight();
            this.mBottom = Math.max(this.mBottom, 0);
            return;
        }
        this.mBottom = 0;
    }

    @Override // com.voxel.recyclerview.widget.RecyclerView
    void dispatchLayout() {
        int i;
        super.dispatchLayout();
        resetOverscrollPositions();
        if (getChildCount() > 0) {
            SpringItemPositioner springItemPositioner = (SpringItemPositioner) getAdapter();
            View childAt = getChildAt(0);
            for (int i2 = 1; i2 < getChildCount(); i2++) {
                View childAt2 = getChildAt(i2);
                if (childAt2.getTop() < childAt.getTop()) {
                    childAt = childAt2;
                }
            }
            int childAdapterPosition = getChildAdapterPosition(childAt);
            if (springItemPositioner.hasUniformViewHeight()) {
                i = (springItemPositioner.getItemViewHeightForPosition(0) * childAdapterPosition) + 0;
            } else {
                int i3 = 0;
                for (int i4 = 0; i4 < childAdapterPosition; i4++) {
                    i3 += springItemPositioner.getItemViewHeightForPosition(i4);
                }
                i = i3;
            }
            this.mCurrentPositionY = i - getLayoutManager().getDecoratedTop(childAt);
            return;
        }
        this.mCurrentPositionY = 0;
    }

    @Override // com.voxel.recyclerview.widget.RecyclerView
    protected void setAdapterInternal(RecyclerView.Adapter adapter, boolean z, boolean z2) {
        if (getAdapter() != null) {
            getAdapter().unregisterAdapterDataObserver(this.mObserver);
        }
        super.setAdapterInternal(adapter, z, z2);
        if (getAdapter() != null) {
            getAdapter().registerAdapterDataObserver(this.mObserver);
        }
        resetOverscrollPositions();
    }

    @Override // com.voxel.recyclerview.widget.RecyclerView, android.view.View
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        if (i == i3 && i2 == i4) {
            return;
        }
        resetOverscrollPositions();
    }
}
