# Umbreon shim. Replaces io.fabric.sdk.android.Fabric.
#
# The real Fabric.with() starts the crash-reporting pipeline and, through
# FabricKitsFinder, is the single edge that made the whole 15 MB AdMob tree
# reachable. Only three launcher classes touch Fabric (Launcher,
# MemoryDumpActivity, FlavorInitializer) and only through the two statics
# below, so a no-op is a complete substitute.
.class public Lio/fabric/sdk/android/Fabric;
.super Ljava/lang/Object;

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method

.method public static isInitialized()Z
    .locals 1
    const/4 v0, 0x0
    return v0
.end method

.method public static varargs with(Landroid/content/Context;[Lio/fabric/sdk/android/Kit;)Lio/fabric/sdk/android/Fabric;
    .locals 1
    const/4 v0, 0x0
    return-object v0
.end method
