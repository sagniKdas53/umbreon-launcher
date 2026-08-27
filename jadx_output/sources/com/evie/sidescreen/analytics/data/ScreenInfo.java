package com.evie.sidescreen.analytics.data;

import java.io.Serializable;

/* loaded from: classes.dex */
public class ScreenInfo implements Serializable {
    private String id;
    private String subtype;
    private String type;

    public ScreenInfo(String str, String str2, String str3) {
        this.type = str;
        this.id = str2;
        this.subtype = str3;
    }

    public String getType() {
        return this.type;
    }

    public String getId() {
        return this.id;
    }

    public String getSubtype() {
        return this.subtype;
    }
}
