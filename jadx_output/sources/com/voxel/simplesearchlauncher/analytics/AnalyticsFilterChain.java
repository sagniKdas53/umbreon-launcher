package com.voxel.simplesearchlauncher.analytics;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class AnalyticsFilterChain extends AnalyticsFilter {
    private final List<AnalyticsFilter> mFilters = new ArrayList();

    @Override // com.voxel.simplesearchlauncher.analytics.AnalyticsFilter
    public boolean allowLocation() {
        if (this.mFilters.size() > 0) {
            boolean z = true;
            Iterator<AnalyticsFilter> it = this.mFilters.iterator();
            while (it.hasNext()) {
                z &= it.next().allowLocation();
            }
            return z;
        }
        return super.allowLocation();
    }

    @Override // com.voxel.simplesearchlauncher.analytics.AnalyticsFilter
    public boolean isLocationUSGeolimited() {
        if (this.mFilters.size() > 0) {
            boolean z = false;
            Iterator<AnalyticsFilter> it = this.mFilters.iterator();
            while (it.hasNext()) {
                z |= it.next().isLocationUSGeolimited();
            }
            return z;
        }
        return super.isLocationUSGeolimited();
    }

    @Override // com.voxel.simplesearchlauncher.analytics.AnalyticsFilter
    public JSONObject filter(JSONObject jSONObject) {
        if (this.mFilters.size() > 0) {
            Iterator<AnalyticsFilter> it = this.mFilters.iterator();
            while (it.hasNext() && (jSONObject = it.next().filter(jSONObject)) != null) {
            }
            return jSONObject;
        }
        return super.filter(jSONObject);
    }

    public void addFilter(AnalyticsFilter analyticsFilter) {
        this.mFilters.add(analyticsFilter);
    }
}
