package com.evie.sidescreen.dagger.external;

import com.evie.sidescreen.firebase.MessagingService;
import dagger.android.AndroidInjector;

/* loaded from: classes.dex */
public abstract class SideScreenAndroidInjectorModule_ContributesMessagingServiceInjector {

    public interface MessagingServiceSubcomponent extends AndroidInjector<MessagingService> {

        public static abstract class Builder extends AndroidInjector.Builder<MessagingService> {
        }
    }
}
