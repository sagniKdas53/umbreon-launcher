# Umbreon shim. FlavorInitializer builds a Crashlytics instance through this
# builder at startup; the chain has to keep working, it just has to produce
# something inert.
.class public Lcom/crashlytics/android/Crashlytics$Builder;
.super Ljava/lang/Object;

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method

.method public build()Lcom/crashlytics/android/Crashlytics;
    .locals 1
    new-instance v0, Lcom/crashlytics/android/Crashlytics;
    invoke-direct {v0}, Lcom/crashlytics/android/Crashlytics;-><init>()V
    return-object v0
.end method

.method public core(Lcom/crashlytics/android/core/CrashlyticsCore;)Lcom/crashlytics/android/Crashlytics$Builder;
    .locals 0
    return-object p0
.end method
