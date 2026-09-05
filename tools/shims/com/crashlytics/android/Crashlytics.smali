# Umbreon shim. Replaces com.crashlytics.android.Crashlytics.
#
# 33 launcher classes call into this, almost all of them
# Crashlytics.logException(e) in a catch block. Swallowing those calls keeps
# every one of those call sites assembling and verifying while removing the
# 1.2 MB Crashlytics implementation and its network stack.
.class public Lcom/crashlytics/android/Crashlytics;
.super Lio/fabric/sdk/android/Kit;

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Lio/fabric/sdk/android/Kit;-><init>()V
    return-void
.end method

.method public static getInstance()Lcom/crashlytics/android/Crashlytics;
    .locals 1
    const/4 v0, 0x0
    return-object v0
.end method

.method public static log(Ljava/lang/String;)V
    .locals 0
    return-void
.end method

.method public static log(ILjava/lang/String;Ljava/lang/String;)V
    .locals 0
    return-void
.end method

.method public static logException(Ljava/lang/Throwable;)V
    .locals 0
    return-void
.end method

.method public static setBool(Ljava/lang/String;Z)V
    .locals 0
    return-void
.end method

.method public static setDouble(Ljava/lang/String;D)V
    .locals 0
    return-void
.end method

.method public static setFloat(Ljava/lang/String;F)V
    .locals 0
    return-void
.end method

.method public static setInt(Ljava/lang/String;I)V
    .locals 0
    return-void
.end method

.method public static setLong(Ljava/lang/String;J)V
    .locals 0
    return-void
.end method

.method public static setString(Ljava/lang/String;Ljava/lang/String;)V
    .locals 0
    return-void
.end method

.method public static setUserEmail(Ljava/lang/String;)V
    .locals 0
    return-void
.end method

.method public static setUserIdentifier(Ljava/lang/String;)V
    .locals 0
    return-void
.end method

.method public static setUserName(Ljava/lang/String;)V
    .locals 0
    return-void
.end method
