package edu.millanet.zowi.presenters.interactive.zowiapps.minigames;

import edu.millanet.zowi.models.commands.Command;
import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenter;
import edu.millanet.zowi.views.interactive.zowiapps.minigames.ZowiRunnerMinigameView;
import edu.millanet.zowi.wireframes.interactive.InteractiveWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface ZowiRunnerMinigamePresenter extends InteractiveBasePresenter<ZowiRunnerMinigameView, InteractiveWireframe> {
    void leftButtonPressed();

    void noTilt();

    void playButtonPressed();

    void rightButtonPressed();

    void stopButtonPressed();

    void tilt(Command.Direction direction);
}
