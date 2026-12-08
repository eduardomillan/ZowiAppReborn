package edu.millanet.zowi.presenters.interactive.timeline;

import edu.millanet.zowi.models.commands.GridCommand;
import edu.millanet.zowi.models.commands.TimelineCommand;
import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenter;
import edu.millanet.zowi.views.interactive.timeline.TimelineView;
import edu.millanet.zowi.wireframes.timeline.TimelineWireframe;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public interface TimelinePresenter extends InteractiveBasePresenter<TimelineView, TimelineWireframe> {
    void addNewAnimationCommandButtonClicked();

    void addNewMouthCommandButtonClicked();

    void addNewMovementCommandButtonClicked();

    void gameReady();

    void helpButtonPressed();

    void homeButtonPressed();

    void loadAndResumeTimeline();

    void playTimelineButtonPressed(List<TimelineCommand> list);

    void saveTimeline(List<TimelineCommand> list);

    void stopTimelineButtonPressed();

    void timelineCommandSelected(GridCommand gridCommand);
}
