package com.aol.mobile.sdk.player.advertisement;

import android.text.TextUtils;
import android.util.Xml;
import com.aol.mobile.sdk.player.advertisement.vrm.VrmAd;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

/* loaded from: classes.dex */
public class VastParser {
    private static boolean getNestingValue(int i, boolean z) throws XmlPullParserException {
        return i == 2 || (i != 3 && z);
    }

    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    public static VrmAd parse(String str) throws XmlPullParserException, IOException {
        String str2;
        boolean z;
        String str3;
        boolean z2;
        String str4;
        boolean z3;
        HashMap hashMap = new HashMap();
        XmlPullParser newPullParser = Xml.newPullParser();
        boolean z4 = false;
        newPullParser.setFeature("http://xmlpull.org/v1/doc/features.html#process-namespaces", false);
        StringReader stringReader = new StringReader(str);
        newPullParser.setInput(stringReader);
        try {
            newPullParser.nextTag();
            newPullParser.require(2, null, "VAST");
            int i = 1;
            String str5 = null;
            String str6 = null;
            String str7 = null;
            String str8 = null;
            boolean z5 = false;
            boolean z6 = false;
            boolean z7 = false;
            boolean z8 = true;
            boolean z9 = false;
            boolean z10 = false;
            while (true) {
                if (newPullParser.next() != i) {
                    String name = newPullParser.getName();
                    if (name != null) {
                        if ("Ad".equals(name)) {
                            if (newPullParser.getEventType() == 2) {
                                for (int i2 = 0; i2 < newPullParser.getAttributeCount(); i2++) {
                                    if (!newPullParser.getAttributeName(i2).equals("sequence")) {
                                        if (newPullParser.getAttributeName(i2).equals("id")) {
                                            str8 = newPullParser.getAttributeValue(i2);
                                        }
                                    } else {
                                        stringReader.close();
                                        return null;
                                    }
                                }
                                i = 1;
                            } else if (newPullParser.getEventType() == 3) {
                                str2 = str7;
                            }
                        }
                        switch (newPullParser.getName()) {
                            case "TrackingEvents":
                                z5 = getNestingValue(newPullParser.getEventType(), z5);
                                z10 = z10;
                                i = 1;
                                continue;
                            case "VideoClicks":
                                z4 = getNestingValue(newPullParser.getEventType(), z4);
                                z10 = z10;
                                i = 1;
                                continue;
                            case "Linear":
                                z6 = getNestingValue(newPullParser.getEventType(), z6);
                                z10 = z10;
                                i = 1;
                                continue;
                            case "InLine":
                                z7 = getNestingValue(newPullParser.getEventType(), z7);
                                z10 = z10;
                                i = 1;
                                continue;
                            case "Wrapper":
                                z10 = getNestingValue(newPullParser.getEventType(), z10);
                                i = 1;
                                continue;
                            default:
                                z = z10;
                                str3 = str7;
                                if (newPullParser.getEventType() != 2) {
                                    break;
                                } else {
                                    if (!z7 && !z) {
                                        z2 = z4;
                                        if (z7 || !z6) {
                                            z3 = z5;
                                        } else {
                                            if ("MediaFile".equals(name) && str5 == null) {
                                                String attributeValue = newPullParser.getAttributeValue(null, "type");
                                                String attributeValue2 = newPullParser.getAttributeValue(null, "scalable");
                                                z3 = z5;
                                                String attributeValue3 = newPullParser.getAttributeValue(null, "maintainAspectRatio");
                                                if (!TextUtils.isEmpty(attributeValue2)) {
                                                    z8 = Boolean.valueOf(attributeValue2).booleanValue();
                                                }
                                                if (!TextUtils.isEmpty(attributeValue3)) {
                                                    z9 = Boolean.valueOf(attributeValue3).booleanValue();
                                                }
                                                if ("video/mp4".equals(attributeValue)) {
                                                    str5 = trim(newPullParser.nextText());
                                                }
                                            } else {
                                                z3 = z5;
                                            }
                                            if ("ClickThrough".equals(name) && str6 == null) {
                                                str6 = trim(newPullParser.nextText());
                                            }
                                        }
                                        str7 = (z || !"VASTAdTagURI".equals(name)) ? str3 : trim(newPullParser.nextText());
                                        z10 = z;
                                        z4 = z2;
                                        z5 = z3;
                                        i = 1;
                                        break;
                                    }
                                    if ("Impression".equals(name) || "Error".equals(name)) {
                                        addTracker(trim(newPullParser.nextText()), name, hashMap);
                                    }
                                    if (z6) {
                                        if (z4 && "ClickTracking".equals(name)) {
                                            addTracker(trim(newPullParser.nextText()), name, hashMap);
                                        }
                                        if (z5 && "Tracking".equals(name)) {
                                            int i3 = 0;
                                            while (true) {
                                                if (i3 < newPullParser.getAttributeCount()) {
                                                    z2 = z4;
                                                    if (newPullParser.getAttributeName(i3).equals("event")) {
                                                        str4 = newPullParser.getAttributeValue(i3);
                                                    } else {
                                                        i3++;
                                                        z4 = z2;
                                                    }
                                                } else {
                                                    z2 = z4;
                                                    str4 = null;
                                                }
                                            }
                                            if (!TextUtils.isEmpty(str4)) {
                                                addTracker(trim(newPullParser.nextText()), str4, hashMap);
                                            }
                                        } else {
                                            z2 = z4;
                                        }
                                    } else {
                                        z2 = z4;
                                    }
                                    if (z7) {
                                    }
                                    z3 = z5;
                                    if (z) {
                                    }
                                    z10 = z;
                                    z4 = z2;
                                    z5 = z3;
                                    i = 1;
                                }
                                break;
                        }
                    } else {
                        z = z10;
                        str3 = str7;
                    }
                    str7 = str3;
                    i = 1;
                    z10 = z;
                } else {
                    str2 = str7;
                }
            }
            if (!TextUtils.isEmpty(str5)) {
                return new VrmAd(str5, str6, new VrmAd.Pixels(hashMap), z8, z9, str8);
            }
            if (!TextUtils.isEmpty(str2)) {
                return new VrmAd(str2, new VrmAd.Pixels(hashMap), z8, z9, str8);
            }
            stringReader.close();
            return null;
        } finally {
            stringReader.close();
        }
    }

    private static void addTracker(String str, String str2, HashMap<String, List<String>> hashMap) throws IOException, XmlPullParserException {
        if (hashMap.get(str2) == null) {
            hashMap.put(str2, new ArrayList());
        }
        hashMap.get(str2).add(str);
    }

    private static String trim(String str) {
        if (str == null) {
            return null;
        }
        return str.trim();
    }
}
