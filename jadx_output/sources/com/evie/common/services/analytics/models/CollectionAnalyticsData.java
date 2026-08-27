package com.evie.common.services.analytics.models;

import com.google.gson.annotations.SerializedName;

/* loaded from: classes.dex */
public class CollectionAnalyticsData {

    @SerializedName("entity_type")
    private String entityType;

    public String toString() {
        return "CollectionAnalyticsData(entityType=" + getEntityType() + ")";
    }

    public String getEntityType() {
        return this.entityType;
    }
}
