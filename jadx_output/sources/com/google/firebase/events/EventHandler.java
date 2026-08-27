package com.google.firebase.events;

/* compiled from: com.google.firebase:firebase-common@@16.0.2 */
/* loaded from: classes.dex */
public interface EventHandler<T> {
    void handle(Event<T> event);
}
