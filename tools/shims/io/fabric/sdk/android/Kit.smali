# Umbreon shim. Replaces io.fabric.sdk.android.Kit.
#
# Fabric's real Kit is the base class every Fabric SDK extends, and the
# launcher only ever uses it as the element type of the `Kit[]` it hands to
# Fabric.with(). Keeping an empty concrete class here preserves that type
# relationship so the call sites assemble and verify unchanged.
.class public Lio/fabric/sdk/android/Kit;
.super Ljava/lang/Object;

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method
