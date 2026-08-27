package com.evie.sidescreen.tiles.ads;

import com.evie.models.sidescreen.data.TileType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/* loaded from: classes.dex */
public abstract class AdUnitPool {
    private final Map<String, Set<AdUnit>> mPreloads = new HashMap();
    private boolean mAlwaysPreload = false;
    private boolean mTestMode = false;

    protected abstract AdUnit generateNewAdUnit(String str);

    public synchronized void preload(TileType tileType) {
        String translateAdType = translateAdType(tileType);
        Set<AdUnit> adUnitSet = getAdUnitSet(translateAdType);
        if (adUnitSet.size() == 0) {
            AdUnit generateNewAdUnit = generateNewAdUnit(translateAdType);
            generateNewAdUnit.setTestMode(this.mTestMode);
            generateNewAdUnit.load();
            adUnitSet.add(generateNewAdUnit);
        }
    }

    private synchronized Set<AdUnit> getAdUnitSet(String str) {
        Set<AdUnit> set;
        set = this.mPreloads.get(str);
        if (set == null) {
            set = new HashSet<>();
            this.mPreloads.put(str, set);
        }
        return set;
    }

    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    public synchronized AdUnit getAdUnit(TileType tileType) {
        AdUnit adUnit;
        Set<AdUnit> adUnitSet = getAdUnitSet(translateAdType(tileType));
        adUnit = null;
        if (adUnitSet.size() == 0) {
            preload(tileType);
        }
        Iterator<AdUnit> it = adUnitSet.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            AdUnit next = it.next();
            if (next.isReady()) {
                adUnit = next;
                break;
            }
        }
        if (adUnit == null) {
            adUnit = adUnitSet.iterator().next();
        }
        adUnitSet.remove(adUnit);
        if (this.mAlwaysPreload && adUnitSet.isEmpty()) {
            preload(tileType);
        }
        return adUnit;
    }

    public synchronized void relinquishUnusedAdUnit(TileType tileType, AdUnit adUnit) {
        if (adUnit.isLoadError()) {
            return;
        }
        getAdUnitSet(translateAdType(tileType)).add(adUnit);
    }

    protected String translateAdType(TileType tileType) {
        return tileType.name();
    }

    public boolean getAlwaysPreload() {
        return this.mAlwaysPreload;
    }
}
