package edu.millanet.zowi.views.interactive.timeline;

import edu.millanet.zowi.models.commands.GridCommand;
import edu.millanet.zowi.models.commands.TimelineCommand;
import edu.millanet.zowi.models.viewmodels.AchievementViewModel;
import edu.millanet.zowi.views.interactive.InteractiveBaseView;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public interface TimelineView extends InteractiveBaseView {
    void addTimelineCommandToTimeline(TimelineCommand timelineCommand);

    void addTimelineCommandsToTimeline(List<TimelineCommand> list);

    void hideCommandsSelector();

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseView
    void showAchievementUnlock(AchievementViewModel achievementViewModel);

    void showCommandIsBeingPlayed(TimelineCommand timelineCommand);

    void showCommandsSelector(List<GridCommand> list);

    void showHelp();

    void showTimelineStoppedPlaying();
}
