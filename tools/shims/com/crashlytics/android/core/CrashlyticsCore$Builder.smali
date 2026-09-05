# Umbreon shim. Note that the stock build already calls disabled(true) on this
# builder, so nothing observable changes by making it inert.
.class public Lcom/crashlytics/android/core/CrashlyticsCore$Builder;
.super Ljava/lang/Object;

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method

.method public build()Lcom/crashlytics/android/core/CrashlyticsCore;
    .locals 1
    new-instance v0, Lcom/crashlytics/android/core/CrashlyticsCore;
    invoke-direct {v0}, Lcom/crashlytics/android/core/CrashlyticsCore;-><init>()V
    return-object v0
.end method

.method public disabled(Z)Lcom/crashlytics/android/core/CrashlyticsCore$Builder;
    .locals 0
    return-object p0
.end method
