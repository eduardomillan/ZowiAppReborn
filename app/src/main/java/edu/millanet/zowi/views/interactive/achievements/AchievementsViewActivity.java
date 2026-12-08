package edu.millanet.zowi.views.interactive.achievements;

import android.os.Bundle;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import edu.millanet.zowi.R;
import edu.millanet.zowi.components.recyclerview.RecyclerAdapter;
import edu.millanet.zowi.components.recyclerview.WrapContentLinearLayoutManager;
import edu.millanet.zowi.components.TvPagerNavigation;
import edu.millanet.zowi.injector.AndroidDependencyInjector;
import edu.millanet.zowi.models.viewmodels.AchievementViewModel;
import edu.millanet.zowi.presenters.interactive.achievements.AchievementsPresenter;
import edu.millanet.zowi.utils.Grove;
import edu.millanet.zowi.views.interactive.InteractiveBaseActivity;
import edu.millanet.zowi.wireframes.achievements.AchievementsWireframe;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public class AchievementsViewActivity extends InteractiveBaseActivity<AchievementsPresenter> implements AchievementsView, edu.millanet.zowi.utils.AdminShortcuts.SequenceListener {
    private RecyclerView animationsRecyclerView;
    private RecyclerView gamesRecyclerView;
    private Button homeButton;
    private RecyclerView movementsRecyclerView;
    private Button unlocker1;
    private Button unlocker2;
    private Button unlocker3;
    private ViewPager viewpager;
    private boolean unlockerCondition1 = false;
    private boolean unlockerCondition2 = false;
    private boolean achievementsUnlocked = false;

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResolvedContentView("activity_achievements_view", R.layout.activity_achievements_view);
        this.viewpager = (ViewPager) findViewById(R.id.activity_achievements_view_pager);
        int margin = (int) (getResources().getDimension(R.dimen.sections_pager_horizontal_margin) * 2.0f);
        this.viewpager.setPageMargin(-margin);
        this.viewpager.setOffscreenPageLimit(this.viewpager.getChildCount());
        this.viewpager.setAdapter(new AchievementsPagerAdapter());
        // Smart TV: flechas para cambiar de categoría de logros sin arrastrar.
        TvPagerNavigation.attach(this.viewpager);
        this.movementsRecyclerView = (RecyclerView) findViewById(R.id.activity_achievements_movements_list);
        WrapContentLinearLayoutManager movementsContentLinearLayoutManager = new WrapContentLinearLayoutManager(this);
        this.movementsRecyclerView.setLayoutManager(movementsContentLinearLayoutManager);
        this.animationsRecyclerView = (RecyclerView) findViewById(R.id.activity_achievements_animations_list);
        WrapContentLinearLayoutManager animationsContentLinearLayoutManager = new WrapContentLinearLayoutManager(this);
        this.animationsRecyclerView.setLayoutManager(animationsContentLinearLayoutManager);
        this.gamesRecyclerView = (RecyclerView) findViewById(R.id.activity_achievements_games_list);
        WrapContentLinearLayoutManager gamesContentLinearLayoutManager = new WrapContentLinearLayoutManager(this);
        this.gamesRecyclerView.setLayoutManager(gamesContentLinearLayoutManager);
        this.homeButton = (Button) findViewById(R.id.activity_achievements_home_button);
        this.homeButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.interactive.achievements.AchievementsViewActivity.1
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ((AchievementsPresenter) AchievementsViewActivity.this.getPresenter()).homeButtonPressed();
            }
        });
        // El truco de las esquinas se puede apagar (`achievements_easter_egg=false` en app_config.properties).
        final boolean easterEgg = edu.millanet.zowi.utils.AdminShortcuts.easterEggEnabled(this);
        this.unlocker1 = (Button) findViewById(R.id.unlocker_button1);
        this.unlocker1.setOnTouchListener(new View.OnTouchListener() { // from class: edu.millanet.zowi.views.interactive.achievements.AchievementsViewActivity.2
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                Grove.d("EASTER EGG: unlock 1", new Object[0]);
                AchievementsViewActivity.this.unlockerCondition1 = easterEgg;
                return false;
            }
        });
        this.unlocker2 = (Button) findViewById(R.id.unlocker_button2);
        this.unlocker2.setOnTouchListener(new View.OnTouchListener() { // from class: edu.millanet.zowi.views.interactive.achievements.AchievementsViewActivity.3
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                Grove.d("EASTER EGG: unlock 2", new Object[0]);
                if (AchievementsViewActivity.this.unlockerCondition1) {
                    AchievementsViewActivity.this.unlockerCondition2 = true;
                }
                return false;
            }
        });
        this.unlocker3 = (Button) findViewById(R.id.unlocker_button3);
        this.unlocker3.setOnTouchListener(new View.OnTouchListener() { // from class: edu.millanet.zowi.views.interactive.achievements.AchievementsViewActivity.4
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                Grove.d("EASTER EGG: unlock 3", new Object[0]);
                if (AchievementsViewActivity.this.unlockerCondition1 && AchievementsViewActivity.this.unlockerCondition2) {
                    unlockEverything();
                }
                return false;
            }
        });
    }

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, android.app.Activity
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        ((AchievementsPresenter) getPresenter()).loadAchievements();
    }

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.BaseActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // edu.millanet.zowi.views.BaseActivity
    public AchievementsPresenter resolvePresenter() {
        AchievementsPresenter presenter = AndroidDependencyInjector.getInstance().provideAchievementsPresenter();
        AchievementsWireframe wireframe = AndroidDependencyInjector.getInstance().provideAchievementsWireframe(this);
        presenter.bindViewAndWireframe(this, wireframe);
        return presenter;
    }

    @Override // edu.millanet.zowi.views.interactive.achievements.AchievementsView
    public void paintAchievements(List<AchievementViewModel> movementsList, List<AchievementViewModel> animationsList, List<AchievementViewModel> gamesList) {
        RecyclerAdapter<AchievementViewModel> movementsAdapter = new RecyclerAdapter<>(movementsList, new AchievementViewHolderResolver());
        this.movementsRecyclerView.setAdapter(movementsAdapter);
        RecyclerAdapter<AchievementViewModel> animationsAdapter = new RecyclerAdapter<>(animationsList, new AchievementViewHolderResolver());
        this.animationsRecyclerView.setAdapter(animationsAdapter);
        RecyclerAdapter<AchievementViewModel> gamesAdapter = new RecyclerAdapter<>(gamesList, new AchievementViewHolderResolver());
        this.gamesRecyclerView.setAdapter(gamesAdapter);
        float achievementRowHeight = getResources().getDimension(R.dimen.achievement_row_item_height);
        this.movementsRecyclerView.getLayoutParams().height = (int) (movementsList.size() * achievementRowHeight);
        this.animationsRecyclerView.getLayoutParams().height = (int) (animationsList.size() * achievementRowHeight);
        this.gamesRecyclerView.getLayoutParams().height = (int) (gamesList.size() * achievementRowHeight);
    }

    static class AchievementsPagerAdapter extends PagerAdapter {
        private final int NUM_PAGES = 3;

        AchievementsPagerAdapter() {
        }

        static class AchievementsPages {
            public static final int ANIMATIONS = 1;
            public static final int GAMES = 2;
            public static final int MOVEMENTS = 0;

            AchievementsPages() {
            }
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public Object instantiateItem(ViewGroup collection, int position) {
            int resId = 0;
            switch (position) {
                case 0:
                    resId = R.id.activity_achievements_movements_layout;
                    break;
                case 1:
                    resId = R.id.activity_achievements_animations_layout;
                    break;
                case 2:
                    resId = R.id.activity_achievements_games_layout;
                    break;
            }
            return collection.findViewById(resId);
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public int getCount() {
            return 3;
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public boolean isViewFromObject(View view, Object object) {
            return view == ((View) object);
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public void destroyItem(View container, int position, Object object) {
            ((ViewPager) container).removeView((View) object);
        }
    }

    /** El truco de las esquinas con las flechas del mando de la TV o del teclado: ↓ ← ↑ → ↑ ←. */
    @Override
    public void onKeySequence(String name) {
        if (edu.millanet.zowi.utils.AdminShortcuts.SEQUENCE_CORNERS.equals(name)
                && edu.millanet.zowi.utils.AdminShortcuts.easterEggEnabled(this)) {
            unlockEverything();
        }
    }

    /** Desbloquea todos los logros (una sola vez por pantalla). */
    private void unlockEverything() {
        if (this.achievementsUnlocked) return;
        ((AchievementsPresenter) getPresenter()).easterEggCombinationPressed();
        this.achievementsUnlocked = true;
        Grove.d("EASTER EGG unlocked!!!", new Object[0]);
    }
}
