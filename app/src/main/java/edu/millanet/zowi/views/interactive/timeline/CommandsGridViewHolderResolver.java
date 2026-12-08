package edu.millanet.zowi.views.interactive.timeline;

import android.content.Context;
import android.view.ViewGroup;
import edu.millanet.zowi.R;
import edu.millanet.zowi.components.recyclerview.RecyclerResolver;
import edu.millanet.zowi.components.recyclerview.RecyclerViewHolder;
import edu.millanet.zowi.models.commands.GridCommand;
import edu.millanet.zowi.views.interactive.timeline.CommandsTileViewHolder;

/* JADX INFO: loaded from: classes.dex */
public class CommandsGridViewHolderResolver extends RecyclerResolver<GridCommand> {
    private CommandsTileViewHolder.CommandItemListener itemListener;

    public CommandsGridViewHolderResolver(CommandsTileViewHolder.CommandItemListener itemListener) {
        this.itemListener = itemListener;
    }

    @Override // edu.millanet.zowi.components.recyclerview.RecyclerResolver
    protected RecyclerViewHolder<? extends GridCommand> getViewHolderFromViewType(int layoutId, ViewGroup parent, Context context) {
        switch (layoutId) {
            case R.layout.command_tile_view /* 2130968617 */:
                return new CommandsTileViewHolder(layoutId, parent, this.itemListener, context);
            default:
                return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // edu.millanet.zowi.components.recyclerview.RecyclerResolver
    public int getItemViewType(GridCommand item) {
        return R.layout.command_tile_view;
    }
}
