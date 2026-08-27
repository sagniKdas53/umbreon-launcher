package com.aol.mobile.sdk.renderer.viewmodel;

import com.aol.mobile.sdk.chromecast.CastVideoVM;
import com.aol.mobile.sdk.renderer.viewmodel.VideoVM;

/* loaded from: classes.dex */
public class CastVideoVMTranslator {
    private CastVideoVM a = new CastVideoVM();
    private VideoVM.Callbacks b;

    public CastVideoVM translate(VideoVM videoVM) {
        if (this.a.callbacks == null) {
            this.a.callbacks = new CastVideoVM.Callbacks() { // from class: com.aol.mobile.sdk.renderer.viewmodel.CastVideoVMTranslator.1
                public void onDurationReceived(long j) {
                    if (CastVideoVMTranslator.this.b == null) {
                        return;
                    }
                    CastVideoVMTranslator.this.b.onDurationReceived(j);
                }

                public void onSeekPerformed() {
                    if (CastVideoVMTranslator.this.b == null) {
                        return;
                    }
                    CastVideoVMTranslator.this.b.onSeekPerformed();
                }

                public void onVideoEnded() {
                    if (CastVideoVMTranslator.this.b == null) {
                        return;
                    }
                    CastVideoVMTranslator.this.b.onVideoEnded();
                }

                public void onVideoPlaybackFlagUpdated(boolean z) {
                    if (CastVideoVMTranslator.this.b == null) {
                        return;
                    }
                    CastVideoVMTranslator.this.b.onVideoPlaybackFlagUpdated(z);
                }

                public void onVideoPositionUpdated(long j) {
                    if (CastVideoVMTranslator.this.b == null) {
                        return;
                    }
                    CastVideoVMTranslator.this.b.onVideoPositionUpdated(j);
                }
            };
        }
        this.a.videoUrl = videoVM.videoUrl;
        this.a.title = videoVM.title;
        this.a.seekPosition = videoVM.seekPosition;
        this.a.currentPosition = videoVM.currentPosition;
        this.a.isMuted = videoVM.isMuted;
        this.a.shouldPlay = videoVM.shouldPlay;
        this.a.isLive = videoVM.isLive;
        this.a.isActive = videoVM.isActive;
        this.a.isCasting = videoVM.isCasting;
        this.a.isAd = videoVM.isAd;
        this.b = videoVM.callbacks;
        return this.a;
    }
}
