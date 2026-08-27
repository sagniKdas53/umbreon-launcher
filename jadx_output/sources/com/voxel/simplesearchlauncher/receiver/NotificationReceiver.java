package com.voxel.simplesearchlauncher.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.voxel.simplesearchlauncher.notification.handlers.BaseHandler;

/* loaded from: classes2.dex */
public class NotificationReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        BaseHandler createHandler = BaseHandler.createHandler(intent);
        if (createHandler == null) {
            return;
        }
        createHandler.handleNotification(context);
    }
}
