package com.aol.mobile.sdk.renderer;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import com.aol.mobile.sdk.annotations.PublicApi;
import com.aol.mobile.sdk.renderer.VideoRenderer;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;

@PublicApi
/* loaded from: classes.dex */
public final class RenderersRegistry {
    public static final String FLAT_RENDERER = "com.onemobilesdk.videorenderer.flat@2.11";
    private final HashMap<String, VideoRenderer.Producer> a = new HashMap<>();

    public RenderersRegistry(Context context) {
        Bundle a = a(context);
        for (String str : a.keySet()) {
            Object obj = a.get(str);
            String str2 = obj instanceof String ? (String) obj : null;
            if (str.startsWith("com.onemobilesdk.videorenderer") && str2 != null) {
                a(str, a(str2));
            }
        }
    }

    private static Bundle a(Context context) {
        try {
            ApplicationInfo applicationInfo = context.getPackageManager().getApplicationInfo(context.getPackageName(), 128);
            if (applicationInfo.metaData != null) {
                return applicationInfo.metaData;
            }
            throw new RuntimeException("No renderers metadata found in AndroidManifest");
        } catch (PackageManager.NameNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    private VideoRenderer.Producer a(String str) {
        try {
            try {
                Object newInstance = Class.forName(str).newInstance();
                if (newInstance instanceof VideoRenderer.Producer) {
                    return (VideoRenderer.Producer) newInstance;
                }
                throw new RuntimeException(str + " is not instance of VideoRenderer.Producer");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        } catch (ClassNotFoundException e2) {
            throw new RuntimeException("Class from metadata not found", e2);
        }
    }

    private void a(String str, VideoRenderer.Producer producer) {
        if (str.length() == 0) {
            throw new IllegalArgumentException("Renderer id must be in format <name@version>");
        }
        if (str.split("@").length != 2) {
            throw new IllegalArgumentException("Renderer id must be in format <name@version>");
        }
        this.a.put(str, producer);
    }

    public VideoRenderer getRenderer(String str, Context context) {
        VideoRenderer.Producer producer = this.a.get(str);
        if (producer != null) {
            return producer.createRenderer(context);
        }
        throw new RuntimeException("No renderer record found for id:" + str);
    }

    public boolean hasRenderer(String str) {
        return this.a.containsKey(str);
    }

    public Collection<String> listRenderersId() {
        return Collections.unmodifiableSet(this.a.keySet());
    }
}
