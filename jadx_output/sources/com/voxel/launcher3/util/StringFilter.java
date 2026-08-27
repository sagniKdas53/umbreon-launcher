package com.voxel.launcher3.util;

import java.util.Set;

/* loaded from: classes.dex */
public abstract class StringFilter {

    /* renamed from: com.voxel.launcher3.util.StringFilter$1, reason: invalid class name */
    static class AnonymousClass1 extends StringFilter {
        @Override // com.voxel.launcher3.util.StringFilter
        public boolean matches(String str) {
            return true;
        }
    }

    public abstract boolean matches(String str);

    /* synthetic */ StringFilter(AnonymousClass1 anonymousClass1) {
        this();
    }

    private StringFilter() {
    }

    public static StringFilter of(final Set<String> set) {
        return new StringFilter() { // from class: com.voxel.launcher3.util.StringFilter.2
            /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
            {
                super(null);
            }

            @Override // com.voxel.launcher3.util.StringFilter
            public boolean matches(String str) {
                return set.contains(str);
            }
        };
    }
}
