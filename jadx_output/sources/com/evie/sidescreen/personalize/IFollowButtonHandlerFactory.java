package com.evie.sidescreen.personalize;

import io.reactivex.disposables.CompositeDisposable;

/* loaded from: classes.dex */
public interface IFollowButtonHandlerFactory {
    IFollowButtonHandler create(FollowState followState, CompositeDisposable compositeDisposable);
}
