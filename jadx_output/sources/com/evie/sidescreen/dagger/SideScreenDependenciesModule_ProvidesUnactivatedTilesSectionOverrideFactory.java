package com.evie.sidescreen.dagger;

import com.evie.sidescreen.mvp.ItemPresenter;
import dagger.internal.Factory;
import java.util.List;

/* loaded from: classes.dex */
public final class SideScreenDependenciesModule_ProvidesUnactivatedTilesSectionOverrideFactory implements Factory<List<ItemPresenter>> {
    private final SideScreenDependenciesModule module;

    public SideScreenDependenciesModule_ProvidesUnactivatedTilesSectionOverrideFactory(SideScreenDependenciesModule sideScreenDependenciesModule) {
        this.module = sideScreenDependenciesModule;
    }

    @Override // javax.inject.Provider
    public List<ItemPresenter> get() {
        return proxyProvidesUnactivatedTilesSectionOverride(this.module);
    }

    public static SideScreenDependenciesModule_ProvidesUnactivatedTilesSectionOverrideFactory create(SideScreenDependenciesModule sideScreenDependenciesModule) {
        return new SideScreenDependenciesModule_ProvidesUnactivatedTilesSectionOverrideFactory(sideScreenDependenciesModule);
    }

    public static List<ItemPresenter> proxyProvidesUnactivatedTilesSectionOverride(SideScreenDependenciesModule sideScreenDependenciesModule) {
        return sideScreenDependenciesModule.providesUnactivatedTilesSectionOverride();
    }
}
