package com.evie.common.services.analytics.models;

/* loaded from: classes.dex */
public class MovieAnalyticsData {
    private String title;
    private Integer year;

    public String toString() {
        return "MovieAnalyticsData(title=" + getTitle() + ", year=" + getYear() + ")";
    }

    public String getTitle() {
        return this.title;
    }

    public Integer getYear() {
        return this.year;
    }
}
