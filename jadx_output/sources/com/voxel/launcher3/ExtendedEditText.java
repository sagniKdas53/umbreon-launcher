package com.voxel.launcher3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import androidx.appcompat.widget.AppCompatEditText;

/* loaded from: classes.dex */
public class ExtendedEditText extends AppCompatEditText {
    private OnBackKeyListener mBackKeyListener;

    public interface OnBackKeyListener {
        boolean onBackKey();
    }

    public ExtendedEditText(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
    }

    public void setOnBackKeyListener(OnBackKeyListener onBackKeyListener) {
        this.mBackKeyListener = onBackKeyListener;
    }

    @Override // android.widget.TextView, android.view.View
    public boolean onKeyPreIme(int i, KeyEvent keyEvent) {
        if (i == 4 && keyEvent.getAction() == 1) {
            OnBackKeyListener onBackKeyListener = this.mBackKeyListener;
            if (onBackKeyListener != null) {
                return onBackKeyListener.onBackKey();
            }
            return false;
        }
        return super.onKeyPreIme(i, keyEvent);
    }
}
