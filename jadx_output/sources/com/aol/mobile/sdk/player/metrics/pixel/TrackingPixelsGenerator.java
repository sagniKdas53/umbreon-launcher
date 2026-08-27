package com.aol.mobile.sdk.player.metrics.pixel;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;

/* loaded from: classes.dex */
public final class TrackingPixelsGenerator {

    public static final class ContextStartedPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public ContextStartedPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public ContextStartedPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public ContextStartedPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public ContextStartedPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public ContextStartedPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public ContextStartedPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public ContextStartedPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public ContextStartedPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public ContextStartedPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public ContextStartedPixel seq(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "seq", str);
            return this;
        }

        public ContextStartedPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public ContextStartedPixel vcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcid", str);
            return this;
        }

        public ContextStartedPixel mpid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "mpid", str);
            return this;
        }

        public ContextStartedPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public ContextStartedPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/context-started.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class VideoPlayPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public VideoPlayPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public VideoPlayPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public VideoPlayPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public VideoPlayPixel vid(String str) {
            TrackingPixelsGenerator.add(this.params, "vid", str);
            return this;
        }

        public VideoPlayPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public VideoPlayPixel vpt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vpt", str);
            return this;
        }

        public VideoPlayPixel w(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "w", str);
            return this;
        }

        public VideoPlayPixel h(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "h", str);
            return this;
        }

        public VideoPlayPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public VideoPlayPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public VideoPlayPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public VideoPlayPixel ts(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ts", str);
            return this;
        }

        public VideoPlayPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public VideoPlayPixel seq(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "seq", str);
            return this;
        }

        public VideoPlayPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public VideoPlayPixel vcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcid", str);
            return this;
        }

        public VideoPlayPixel mpid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "mpid", str);
            return this;
        }

        public VideoPlayPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public VideoPlayPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/video-play.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class VideoDecilesPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public VideoDecilesPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public VideoDecilesPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public VideoDecilesPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public VideoDecilesPixel vid(String str) {
            TrackingPixelsGenerator.add(this.params, "vid", str);
            return this;
        }

        public VideoDecilesPixel d(String str) {
            TrackingPixelsGenerator.add(this.params, "d", str);
            return this;
        }

        public VideoDecilesPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public VideoDecilesPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public VideoDecilesPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public VideoDecilesPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public VideoDecilesPixel vpt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vpt", str);
            return this;
        }

        public VideoDecilesPixel ts(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ts", str);
            return this;
        }

        public VideoDecilesPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public VideoDecilesPixel seq(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "seq", str);
            return this;
        }

        public VideoDecilesPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public VideoDecilesPixel vcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcid", str);
            return this;
        }

        public VideoDecilesPixel mpid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "mpid", str);
            return this;
        }

        public VideoDecilesPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public VideoDecilesPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/video-decile.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class VideoQuartilesPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public VideoQuartilesPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public VideoQuartilesPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public VideoQuartilesPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public VideoQuartilesPixel vid(String str) {
            TrackingPixelsGenerator.add(this.params, "vid", str);
            return this;
        }

        public VideoQuartilesPixel q(String str) {
            TrackingPixelsGenerator.add(this.params, "q", str);
            return this;
        }

        public VideoQuartilesPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public VideoQuartilesPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public VideoQuartilesPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public VideoQuartilesPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public VideoQuartilesPixel vpt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vpt", str);
            return this;
        }

        public VideoQuartilesPixel ts(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ts", str);
            return this;
        }

        public VideoQuartilesPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public VideoQuartilesPixel seq(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "seq", str);
            return this;
        }

        public VideoQuartilesPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public VideoQuartilesPixel vcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcid", str);
            return this;
        }

        public VideoQuartilesPixel mpid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "mpid", str);
            return this;
        }

        public VideoQuartilesPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public VideoQuartilesPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/video-quartile.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class VideoTimePixel {
        private final ArrayList<String> params = new ArrayList<>();

        public VideoTimePixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public VideoTimePixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public VideoTimePixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public VideoTimePixel vid(String str) {
            TrackingPixelsGenerator.add(this.params, "vid", str);
            return this;
        }

        public VideoTimePixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public VideoTimePixel vpt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vpt", str);
            return this;
        }

        public VideoTimePixel t(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "t", str);
            return this;
        }

        public VideoTimePixel pct(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pct", str);
            return this;
        }

        public VideoTimePixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public VideoTimePixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public VideoTimePixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public VideoTimePixel ts(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ts", str);
            return this;
        }

        public VideoTimePixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public VideoTimePixel seq(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "seq", str);
            return this;
        }

        public VideoTimePixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public VideoTimePixel vcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcid", str);
            return this;
        }

        public VideoTimePixel mpid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "mpid", str);
            return this;
        }

        public VideoTimePixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public VideoTimePixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/video-time.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class VideoStatsPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public VideoStatsPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public VideoStatsPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public VideoStatsPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public VideoStatsPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public VideoStatsPixel nv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "nv", str);
            return this;
        }

        public VideoStatsPixel t(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "t", str);
            return this;
        }

        public VideoStatsPixel ac(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ac", str);
            return this;
        }

        public VideoStatsPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public VideoStatsPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public VideoStatsPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public VideoStatsPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public VideoStatsPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public VideoStatsPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public VideoStatsPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/video-stats.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class SlotOppPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public SlotOppPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public SlotOppPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public SlotOppPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public SlotOppPixel at(String str) {
            TrackingPixelsGenerator.add(this.params, "at", str);
            return this;
        }

        public SlotOppPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public SlotOppPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public SlotOppPixel slot(String str) {
            TrackingPixelsGenerator.add(this.params, "slot", str);
            return this;
        }

        public SlotOppPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public SlotOppPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public SlotOppPixel ps(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ps", str);
            return this;
        }

        public SlotOppPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public SlotOppPixel txid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "txid", str);
            return this;
        }

        public SlotOppPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public SlotOppPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public SlotOppPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public SlotOppPixel s(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "s", str);
            return this;
        }

        public SlotOppPixel w(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "w", str);
            return this;
        }

        public SlotOppPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/slot-opp.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdRequestPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdRequestPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdRequestPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public AdRequestPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdRequestPixel at(String str) {
            TrackingPixelsGenerator.add(this.params, "at", str);
            return this;
        }

        public AdRequestPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdRequestPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public AdRequestPixel asn(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "asn", str);
            return this;
        }

        public AdRequestPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public AdRequestPixel ps(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ps", str);
            return this;
        }

        public AdRequestPixel txid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "txid", str);
            return this;
        }

        public AdRequestPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public AdRequestPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public AdRequestPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public AdRequestPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdRequestPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdRequestPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/ad-request.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdServerRequestPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdServerRequestPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdServerRequestPixel bcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bcid", str);
            return this;
        }

        public AdServerRequestPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdServerRequestPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdServerRequestPixel rid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rid", str);
            return this;
        }

        public AdServerRequestPixel ps(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ps", str);
            return this;
        }

        public AdServerRequestPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public AdServerRequestPixel uuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "uuid", str);
            return this;
        }

        public AdServerRequestPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdServerRequestPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdServerRequestPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "ads/ad-request.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdIssuePixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdIssuePixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdIssuePixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public AdIssuePixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdIssuePixel v(String str) {
            TrackingPixelsGenerator.add(this.params, "v", str);
            return this;
        }

        public AdIssuePixel at(String str) {
            TrackingPixelsGenerator.add(this.params, "at", str);
            return this;
        }

        public AdIssuePixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdIssuePixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public AdIssuePixel dt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "dt", str);
            return this;
        }

        public AdIssuePixel stg(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "stg", str);
            return this;
        }

        public AdIssuePixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public AdIssuePixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public AdIssuePixel ps(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ps", str);
            return this;
        }

        public AdIssuePixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public AdIssuePixel txid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "txid", str);
            return this;
        }

        public AdIssuePixel rid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rid", str);
            return this;
        }

        public AdIssuePixel rcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rcid", str);
            return this;
        }

        public AdIssuePixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public AdIssuePixel aen(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "aen", str);
            return this;
        }

        public AdIssuePixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdIssuePixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdIssuePixel aid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "aid", str);
            return this;
        }

        public AdIssuePixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/ad-issue.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdViewTimePixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdViewTimePixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdViewTimePixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public AdViewTimePixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdViewTimePixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdViewTimePixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public AdViewTimePixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public AdViewTimePixel s(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "s", str);
            return this;
        }

        public AdViewTimePixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public AdViewTimePixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public AdViewTimePixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdViewTimePixel txid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "txid", str);
            return this;
        }

        public AdViewTimePixel rid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rid", str);
            return this;
        }

        public AdViewTimePixel adid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "adid", str);
            return this;
        }

        public AdViewTimePixel t(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "t", str);
            return this;
        }

        public AdViewTimePixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public AdViewTimePixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdViewTimePixel al(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "al", str);
            return this;
        }

        public AdViewTimePixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/ad-view-time.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdEngineRequestPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdEngineRequestPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdEngineRequestPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public AdEngineRequestPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdEngineRequestPixel v(String str) {
            TrackingPixelsGenerator.add(this.params, "v", str);
            return this;
        }

        public AdEngineRequestPixel at(String str) {
            TrackingPixelsGenerator.add(this.params, "at", str);
            return this;
        }

        public AdEngineRequestPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdEngineRequestPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public AdEngineRequestPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public AdEngineRequestPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public AdEngineRequestPixel ps(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ps", str);
            return this;
        }

        public AdEngineRequestPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public AdEngineRequestPixel txid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "txid", str);
            return this;
        }

        public AdEngineRequestPixel rid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rid", str);
            return this;
        }

        public AdEngineRequestPixel rcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rcid", str);
            return this;
        }

        public AdEngineRequestPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public AdEngineRequestPixel aen(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "aen", str);
            return this;
        }

        public AdEngineRequestPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdEngineRequestPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdEngineRequestPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/ad-engine-request.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdEngineResponsePixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdEngineResponsePixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdEngineResponsePixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public AdEngineResponsePixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdEngineResponsePixel v(String str) {
            TrackingPixelsGenerator.add(this.params, "v", str);
            return this;
        }

        public AdEngineResponsePixel at(String str) {
            TrackingPixelsGenerator.add(this.params, "at", str);
            return this;
        }

        public AdEngineResponsePixel ar(String str) {
            TrackingPixelsGenerator.add(this.params, "ar", str);
            return this;
        }

        public AdEngineResponsePixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdEngineResponsePixel aert(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "aert", str);
            return this;
        }

        public AdEngineResponsePixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public AdEngineResponsePixel to(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "to", str);
            return this;
        }

        public AdEngineResponsePixel ft(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ft", str);
            return this;
        }

        public AdEngineResponsePixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public AdEngineResponsePixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public AdEngineResponsePixel ps(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ps", str);
            return this;
        }

        public AdEngineResponsePixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public AdEngineResponsePixel txid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "txid", str);
            return this;
        }

        public AdEngineResponsePixel rid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rid", str);
            return this;
        }

        public AdEngineResponsePixel rcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rcid", str);
            return this;
        }

        public AdEngineResponsePixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public AdEngineResponsePixel aen(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "aen", str);
            return this;
        }

        public AdEngineResponsePixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdEngineResponsePixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdEngineResponsePixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/ad-engine-response.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdEngineFlowPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdEngineFlowPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdEngineFlowPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public AdEngineFlowPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdEngineFlowPixel v(String str) {
            TrackingPixelsGenerator.add(this.params, "v", str);
            return this;
        }

        public AdEngineFlowPixel at(String str) {
            TrackingPixelsGenerator.add(this.params, "at", str);
            return this;
        }

        public AdEngineFlowPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdEngineFlowPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public AdEngineFlowPixel w(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "w", str);
            return this;
        }

        public AdEngineFlowPixel h(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "h", str);
            return this;
        }

        public AdEngineFlowPixel ap(String str) {
            TrackingPixelsGenerator.add(this.params, "ap", str);
            return this;
        }

        public AdEngineFlowPixel stg(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "stg", str);
            return this;
        }

        public AdEngineFlowPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public AdEngineFlowPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public AdEngineFlowPixel ps(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ps", str);
            return this;
        }

        public AdEngineFlowPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public AdEngineFlowPixel txid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "txid", str);
            return this;
        }

        public AdEngineFlowPixel rid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rid", str);
            return this;
        }

        public AdEngineFlowPixel rcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rcid", str);
            return this;
        }

        public AdEngineFlowPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public AdEngineFlowPixel aen(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "aen", str);
            return this;
        }

        public AdEngineFlowPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdEngineFlowPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdEngineFlowPixel aid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "aid", str);
            return this;
        }

        public AdEngineFlowPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/ad-engine-flow.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdViewabilityPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdViewabilityPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdViewabilityPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public AdViewabilityPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdViewabilityPixel v(String str) {
            TrackingPixelsGenerator.add(this.params, "v", str);
            return this;
        }

        public AdViewabilityPixel ap(String str) {
            TrackingPixelsGenerator.add(this.params, "ap", str);
            return this;
        }

        public AdViewabilityPixel at(String str) {
            TrackingPixelsGenerator.add(this.params, "at", str);
            return this;
        }

        public AdViewabilityPixel vstd(String str) {
            TrackingPixelsGenerator.add(this.params, "vstd", str);
            return this;
        }

        public AdViewabilityPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public AdViewabilityPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdViewabilityPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public AdViewabilityPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public AdViewabilityPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public AdViewabilityPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public AdViewabilityPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdViewabilityPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdViewabilityPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/mrc-ad-view.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class ImpressionsPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public ImpressionsPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public ImpressionsPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public ImpressionsPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public ImpressionsPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public ImpressionsPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public ImpressionsPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public ImpressionsPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public ImpressionsPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public ImpressionsPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/impression.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class VideoImpressionPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public VideoImpressionPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public VideoImpressionPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public VideoImpressionPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public VideoImpressionPixel vid(String str) {
            TrackingPixelsGenerator.add(this.params, "vid", str);
            return this;
        }

        public VideoImpressionPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public VideoImpressionPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public VideoImpressionPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public VideoImpressionPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public VideoImpressionPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public VideoImpressionPixel vpt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vpt", str);
            return this;
        }

        public VideoImpressionPixel ts(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ts", str);
            return this;
        }

        public VideoImpressionPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public VideoImpressionPixel w(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "w", str);
            return this;
        }

        public VideoImpressionPixel h(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "h", str);
            return this;
        }

        public VideoImpressionPixel vcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcid", str);
            return this;
        }

        public VideoImpressionPixel mpid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "mpid", str);
            return this;
        }

        public VideoImpressionPixel seq(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "seq", str);
            return this;
        }

        public VideoImpressionPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/video-impression.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class DisplaysPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public DisplaysPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public DisplaysPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public DisplaysPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public DisplaysPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public DisplaysPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public DisplaysPixel dt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "dt", str);
            return this;
        }

        public DisplaysPixel w(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "w", str);
            return this;
        }

        public DisplaysPixel h(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "h", str);
            return this;
        }

        public DisplaysPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public DisplaysPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public DisplaysPixel r(String str) {
            TrackingPixelsGenerator.add(this.params, "r", str);
            return this;
        }

        public DisplaysPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public DisplaysPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public DisplaysPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "trk/display.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class AdStartPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public AdStartPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public AdStartPixel bcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bcid", str);
            return this;
        }

        public AdStartPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public AdStartPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public AdStartPixel rid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "rid", str);
            return this;
        }

        public AdStartPixel ps(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ps", str);
            return this;
        }

        public AdStartPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public AdStartPixel uuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "uuid", str);
            return this;
        }

        public AdStartPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public AdStartPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public AdStartPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "ads/ad-start.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class Video3SecPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public Video3SecPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public Video3SecPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public Video3SecPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public Video3SecPixel vid(String str) {
            TrackingPixelsGenerator.add(this.params, "vid", str);
            return this;
        }

        public Video3SecPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public Video3SecPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public Video3SecPixel seq(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "seq", str);
            return this;
        }

        public Video3SecPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public Video3SecPixel vpt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vpt", str);
            return this;
        }

        public Video3SecPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public Video3SecPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public Video3SecPixel app_id(String str) {
            TrackingPixelsGenerator.add(this.params, "app_id", str);
            return this;
        }

        public Video3SecPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public Video3SecPixel vcid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcid", str);
            return this;
        }

        public Video3SecPixel mpid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "mpid", str);
            return this;
        }

        public Video3SecPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public Video3SecPixel bft(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bft", str);
            return this;
        }

        public Video3SecPixel bit(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bit", str);
            return this;
        }

        public Video3SecPixel cvt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "cvt", str);
            return this;
        }

        public Video3SecPixel vcdn(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcdn", str);
            return this;
        }

        public Video3SecPixel apid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "apid", str);
            return this;
        }

        public Video3SecPixel pvwsound(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "p.vw.sound", str);
            return this;
        }

        public String get() {
            return "trk/video-3sec.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class HeartbeatPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public HeartbeatPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public HeartbeatPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public HeartbeatPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public HeartbeatPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public HeartbeatPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public HeartbeatPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public HeartbeatPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public HeartbeatPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public HeartbeatPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public HeartbeatPixel app_id(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "app_id", str);
            return this;
        }

        public HeartbeatPixel cvt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "cvt", str);
            return this;
        }

        public HeartbeatPixel t(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "t", str);
            return this;
        }

        public HeartbeatPixel seq(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "seq", str);
            return this;
        }

        public HeartbeatPixel w(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "w", str);
            return this;
        }

        public HeartbeatPixel h(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "h", str);
            return this;
        }

        public HeartbeatPixel vpt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vpt", str);
            return this;
        }

        public HeartbeatPixel bft(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bft", str);
            return this;
        }

        public HeartbeatPixel bit(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bit", str);
            return this;
        }

        public HeartbeatPixel vcdn(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vcdn", str);
            return this;
        }

        public HeartbeatPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public HeartbeatPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public HeartbeatPixel apid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "apid", str);
            return this;
        }

        public HeartbeatPixel pvwsound(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "p.vw.sound", str);
            return this;
        }

        public String get() {
            return "lstr/heartbeat.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class IntentPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public IntentPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public IntentPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public IntentPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public IntentPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public IntentPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public IntentPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public IntentPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public IntentPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public IntentPixel url(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "url", str);
            return this;
        }

        public IntentPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public IntentPixel it(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "it", str);
            return this;
        }

        public IntentPixel app_id(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "app_id", str);
            return this;
        }

        public IntentPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public IntentPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "qoe/intent.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class StartPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public StartPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public StartPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public StartPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public StartPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public StartPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public StartPixel it(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "it", str);
            return this;
        }

        public StartPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public StartPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public StartPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public StartPixel url(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "url", str);
            return this;
        }

        public StartPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public StartPixel app_id(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "app_id", str);
            return this;
        }

        public StartPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public StartPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "qoe/start.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class ErrorPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public ErrorPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public ErrorPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public ErrorPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public ErrorPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public ErrorPixel msg(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "msg", str);
            return this;
        }

        public ErrorPixel ec(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "ec", str);
            return this;
        }

        public ErrorPixel it(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "it", str);
            return this;
        }

        public ErrorPixel t(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "t", str);
            return this;
        }

        public ErrorPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public ErrorPixel url(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "url", str);
            return this;
        }

        public ErrorPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public ErrorPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public ErrorPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public ErrorPixel app_id(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "app_id", str);
            return this;
        }

        public ErrorPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public ErrorPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "qoe/error.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class RayLoadPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public RayLoadPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public RayLoadPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public RayLoadPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public RayLoadPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public RayLoadPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public RayLoadPixel it(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "it", str);
            return this;
        }

        public RayLoadPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public RayLoadPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public RayLoadPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public RayLoadPixel t(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "t", str);
            return this;
        }

        public RayLoadPixel url(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "url", str);
            return this;
        }

        public RayLoadPixel lvl(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "lvl", str);
            return this;
        }

        public RayLoadPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public RayLoadPixel app_id(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "app_id", str);
            return this;
        }

        public RayLoadPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public RayLoadPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "qoe/ray-load.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class BufferStartPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public BufferStartPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public BufferStartPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public BufferStartPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public BufferStartPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public BufferStartPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public BufferStartPixel it(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "it", str);
            return this;
        }

        public BufferStartPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public BufferStartPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public BufferStartPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public BufferStartPixel t(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "t", str);
            return this;
        }

        public BufferStartPixel url(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "url", str);
            return this;
        }

        public BufferStartPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public BufferStartPixel app_id(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "app_id", str);
            return this;
        }

        public BufferStartPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public BufferStartPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "qoe/buffer-start.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    public static final class BufferEndPixel {
        private final ArrayList<String> params = new ArrayList<>();

        public BufferEndPixel pid(String str) {
            TrackingPixelsGenerator.add(this.params, "pid", str);
            return this;
        }

        public BufferEndPixel bid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bid", str);
            return this;
        }

        public BufferEndPixel bcid(String str) {
            TrackingPixelsGenerator.add(this.params, "bcid", str);
            return this;
        }

        public BufferEndPixel sid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "sid", str);
            return this;
        }

        public BufferEndPixel vid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vid", str);
            return this;
        }

        public BufferEndPixel it(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "it", str);
            return this;
        }

        public BufferEndPixel bt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "bt", str);
            return this;
        }

        public BufferEndPixel pv(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pv", str);
            return this;
        }

        public BufferEndPixel pt(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "pt", str);
            return this;
        }

        public BufferEndPixel r(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "r", str);
            return this;
        }

        public BufferEndPixel t(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "t", str);
            return this;
        }

        public BufferEndPixel url(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "url", str);
            return this;
        }

        public BufferEndPixel vvuid(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "vvuid", str);
            return this;
        }

        public BufferEndPixel app_id(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "app_id", str);
            return this;
        }

        public BufferEndPixel cb(String str) {
            TrackingPixelsGenerator.add(this.params, "cb", str);
            return this;
        }

        public BufferEndPixel mfwsitesection(String str) {
            TrackingPixelsGenerator.addIfNotNull(this.params, "m.fwsitesection", str);
            return this;
        }

        public String get() {
            return "qoe/buffer-end.gif?" + TrackingPixelsGenerator.join("&", this.params);
        }
    }

    static void addIfNotNull(ArrayList<String> arrayList, String str, String str2) {
        if (str == null || str2 == null) {
            return;
        }
        add(arrayList, str, str2);
    }

    static void add(ArrayList<String> arrayList, String str, String str2) {
        try {
            arrayList.add(URLEncoder.encode(str, "UTF-8") + "=" + URLEncoder.encode(str2, "UTF-8"));
        } catch (UnsupportedEncodingException unused) {
        }
    }

    public static String join(CharSequence charSequence, Iterable iterable) {
        StringBuilder sb = new StringBuilder();
        boolean z = true;
        for (Object obj : iterable) {
            if (z) {
                z = false;
            } else {
                sb.append(charSequence);
            }
            sb.append(obj);
        }
        return sb.toString();
    }
}
