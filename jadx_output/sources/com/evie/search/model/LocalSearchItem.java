package com.evie.search.model;

import android.content.ComponentName;
import android.net.Uri;
import java.util.List;

/* loaded from: classes.dex */
public class LocalSearchItem {
    private String imageUrl;
    private List<SearchKeywordItem> keywords;
    private String label;
    private String link;
    private String note;
    private float rank;
    private String type;

    public String getImageUrl() {
        return this.imageUrl;
    }

    public String getLink() {
        return this.link;
    }

    public String getLabel() {
        return this.label;
    }

    public String getNote() {
        return this.note;
    }

    public List<SearchKeywordItem> getKeywords() {
        return this.keywords;
    }

    public String getType() {
        return this.type;
    }

    public float getRank() {
        return this.rank;
    }

    public LocalSearchItem(String str, String str2, List<SearchKeywordItem> list, String str3) {
        this.link = str;
        this.label = str2;
        this.keywords = list;
        this.type = str3;
    }

    public LocalSearchItem(String str, String str2, String str3, List<SearchKeywordItem> list, String str4) {
        this.link = str;
        this.label = str2;
        this.note = str3;
        this.keywords = list;
        this.type = str4;
    }

    public LocalSearchItem(RecentItem recentItem) {
        this.imageUrl = recentItem.getImageUrl();
        this.link = recentItem.getLink();
        this.label = recentItem.getLabel();
        this.type = recentItem.getType();
    }

    public void setImageUrl(String str) {
        this.imageUrl = str;
    }

    public void setRank(float f) {
        this.rank = f;
    }

    public int hashCode() {
        return this.link.hashCode();
    }

    public boolean equals(Object obj) {
        return (obj instanceof LocalSearchItem) && this.link.equals(((LocalSearchItem) obj).getLink());
    }

    public ComponentName getComponentName() {
        String str;
        String[] split;
        if (!"LOCAL_APP".equals(this.type) || (str = this.link) == null) {
            return null;
        }
        Uri parse = Uri.parse(str);
        if ("app".equals(parse.getScheme()) && (split = parse.getSchemeSpecificPart().split("\\|")) != null && split.length == 2) {
            return new ComponentName(split[0], split[1]);
        }
        return null;
    }
}
