package com.evie.sidescreen;

import android.view.View;
import android.view.ViewGroup;
import com.evie.sidescreen.mvp.MvpViewHolder;

/* loaded from: classes.dex */
public class TopEmptyViewHolder extends MvpViewHolder<TopEmptyItemPresenter> {
    public static final int ID = R.layout.ss_top_empty_item;

    public TopEmptyViewHolder(View view) {
        super(view);
    }

    public void setHeight(int i) {
        ViewGroup.LayoutParams layoutParams = this.itemView.getLayoutParams();
        layoutParams.height = i;
        this.itemView.setLayoutParams(layoutParams);
    }
}
