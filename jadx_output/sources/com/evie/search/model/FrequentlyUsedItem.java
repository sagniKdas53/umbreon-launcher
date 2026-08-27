package com.evie.search.model;

import android.content.Intent;

/* loaded from: classes.dex */
public class FrequentlyUsedItem {
    private String imageUrl;
    private Intent intent;

    public Intent getIntent() {
        return this.intent;
    }

    public String getImageUrl() {
        return this.imageUrl;
    }

    public FrequentlyUsedItem(Intent intent) {
        this.intent = intent;
    }

    public void setImageUrl(String str) {
        this.imageUrl = str;
    }
}
