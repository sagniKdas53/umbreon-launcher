package org.schema.evie.ads;

/* loaded from: classes2.dex */
public class MillennialMediaAd extends Ad {
    @Override // org.schema.evie.ads.Ad, org.schema.Thing, org.schema.Id
    public String toString() {
        return "MillennialMediaAd(super=" + super.toString() + ")";
    }

    @Override // org.schema.evie.ads.Ad, org.schema.Thing, org.schema.Id
    protected boolean canEqual(Object obj) {
        return obj instanceof MillennialMediaAd;
    }

    @Override // org.schema.evie.ads.Ad, org.schema.Thing, org.schema.Id
    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        return (obj instanceof MillennialMediaAd) && ((MillennialMediaAd) obj).canEqual(this) && super.equals(obj);
    }

    @Override // org.schema.evie.ads.Ad, org.schema.Thing, org.schema.Id
    public int hashCode() {
        return super.hashCode();
    }
}
