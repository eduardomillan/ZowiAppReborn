package edu.millanet.zowi.views.interactive.achievements;

import android.content.Context;
import android.view.ViewGroup;
import edu.millanet.zowi.R;
import edu.millanet.zowi.components.recyclerview.RecyclerResolver;
import edu.millanet.zowi.components.recyclerview.RecyclerViewHolder;
import edu.millanet.zowi.models.viewmodels.AchievementViewModel;

/* JADX INFO: loaded from: classes.dex */
public class AchievementViewHolderResolver extends RecyclerResolver<AchievementViewModel> {
    @Override // edu.millanet.zowi.components.recyclerview.RecyclerResolver
    protected RecyclerViewHolder<? extends AchievementViewModel> getViewHolderFromViewType(int layoutId, ViewGroup parent, Context context) {
        switch (layoutId) {
            case R.layout.achievement_row_view /* 2130968601 */:
                return new AchievementRowViewHolder(layoutId, parent, context);
            default:
                return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // edu.millanet.zowi.components.recyclerview.RecyclerResolver
    public int getItemViewType(AchievementViewModel item) {
        return R.layout.achievement_row_view;
    }
}
