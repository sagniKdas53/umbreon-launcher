package com.evie.sidescreen.tiles.ads;

import android.view.View;
import com.evie.models.sidescreen.data.SideScreenContentTile;
import com.evie.sidescreen.analytics.AnalyticsModel;
import com.evie.sidescreen.analytics.data.ScreenInfo;
import com.google.auto.factory.AutoFactory;
import com.google.auto.factory.Provided;
import java.util.Map;
import org.schema.evie.ads.Ad;

@AutoFactory
/* loaded from: classes.dex */
public class HeroAdMediationItemPresenter extends AbstractAdMediationItemPresenter<HeroAdMediationViewHolder> {
    protected HeroAdMediationItemPresenter(SideScreenContentTile sideScreenContentTile, Ad ad, ScreenInfo screenInfo, @Provided Map<String, AdUnitPool> map, @Provided Map<String, AdTilePresenterFactory> map2, @Provided AnalyticsModel analyticsModel) {
        super(sideScreenContentTile, ad, screenInfo, map, map2, analyticsModel);
    }

    @Override // com.evie.sidescreen.mvp.ItemPresenter
    protected int getType() {
        return HeroAdMediationViewHolder.ID;
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // com.evie.sidescreen.mvp.ItemPresenter
    public HeroAdMediationViewHolder createViewHolderInstance(View view) {
        return new HeroAdMediationViewHolder(view);
    }
}
