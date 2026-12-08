package edu.millanet.zowi.views.wizard;

import android.os.Bundle;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import edu.millanet.zowi.R;
import edu.millanet.zowi.components.EduBar;
import edu.millanet.zowi.components.NonSwipeableViewPager;
import edu.millanet.zowi.injector.AndroidDependencyInjector;
import edu.millanet.zowi.presenters.wizard.WizardPresenter;
import edu.millanet.zowi.utils.NameValidator;
import edu.millanet.zowi.utils.ToastUtils;
import edu.millanet.zowi.views.BaseActivity;
import edu.millanet.zowi.wireframes.wizard.WizardWireframe;

/* JADX INFO: loaded from: classes.dex */
public class WizardViewActivity extends BaseActivity<WizardPresenter> implements WizardView {
    private Button connectToZowiButton;
    private String connectedZowiDeviceAddress;
    private View dismissWizardButton;
    protected EduBar eduBar;
    private Button findZowisButton;
    private EditText nameEditText;
    private View noZowisFoundWizardLayout;
    private View retryDismissWizardButton;
    private Button retryFindZowisButton;
    private ProgressBar searchingProgressBar;
    private View searchingWizardLayout;
    private Button setNameButton;
    private NonSwipeableViewPager viewPager;

    @Override // edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResolvedContentView("activity_wizard_view", R.layout.activity_wizard_view);
        this.viewPager = (NonSwipeableViewPager) findResolvedView("activity_wizard_view_pager", R.id.activity_wizard_view_pager);
        this.searchingWizardLayout = findResolvedView("searching_wizard_layout", R.id.searching_wizard_layout);
        this.noZowisFoundWizardLayout = findResolvedView("no_zowis_found_wizard_layout", R.id.no_zowis_found_wizard_layout);
        this.nameEditText = (EditText) findResolvedView("wizard_name_edit_text", R.id.wizard_name_edit_text);
        this.eduBar = (EduBar) findResolvedView("wizard_edubar", R.id.wizard_edubar);
        if (this.nameEditText != null) {
            this.nameEditText.addTextChangedListener(new TextWatcher() { // from class: edu.millanet.zowi.views.wizard.WizardViewActivity.1
                private String textBeforeLastChange = "";

                @Override // android.text.TextWatcher
                public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                }

                @Override // android.text.TextWatcher
                public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                }

                @Override // android.text.TextWatcher
                public void afterTextChanged(Editable editable) {
                    if (WizardViewActivity.this.nameEditText.getText().length() <= 0 || NameValidator.isNameValid(WizardViewActivity.this.nameEditText.getText().toString())) {
                        this.textBeforeLastChange = WizardViewActivity.this.nameEditText.getText().toString();
                        return;
                    }
                    WizardViewActivity.this.nameEditText.setText(this.textBeforeLastChange);
                    WizardViewActivity.this.nameEditText.setSelection(this.textBeforeLastChange.length());
                    ToastUtils.showNonOverlappingToast(WizardViewActivity.this, R.string.wizard_connecting_set_name_warning_text, 0);
                }
            });
        }
        this.findZowisButton = (Button) findResolvedView("wizard_find_zowis_button", R.id.wizard_find_zowis_button);
        if (this.findZowisButton != null) {
            this.findZowisButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.wizard.WizardViewActivity.2
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    ((WizardPresenter) WizardViewActivity.this.getPresenter()).findZowis();
                }
            });
        }
        this.dismissWizardButton = findResolvedView("wizard_dismiss_button", R.id.wizard_dismiss_button);
        if (this.dismissWizardButton != null) {
            this.dismissWizardButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.wizard.WizardViewActivity.3
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    ((WizardPresenter) WizardViewActivity.this.getPresenter()).dismissWizard();
                }
            });
        }
        this.retryDismissWizardButton = findResolvedView("wizard_retry_dismiss_button", R.id.wizard_retry_dismiss_button);
        if (this.retryDismissWizardButton != null) {
            this.retryDismissWizardButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.wizard.WizardViewActivity.4
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    ((WizardPresenter) WizardViewActivity.this.getPresenter()).dismissWizard();
                }
            });
        }
        this.retryFindZowisButton = (Button) findResolvedView("wizard_retry_find_zowis_button", R.id.wizard_retry_find_zowis_button);
        if (this.retryFindZowisButton != null) {
            this.retryFindZowisButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.wizard.WizardViewActivity.5
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    ((WizardPresenter) WizardViewActivity.this.getPresenter()).findZowis();
                }
            });
        }
        this.connectToZowiButton = (Button) findResolvedView("wizard_connect_to_zowi_button", R.id.wizard_connect_to_zowi_button);
        if (this.connectToZowiButton != null) {
            this.connectToZowiButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.wizard.WizardViewActivity.6
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    WizardViewActivity.this.connectToZowiButton.setEnabled(false);
                    WizardViewActivity.this.connectToZowiButton.setText(WizardViewActivity.this.getString(R.string.wizard_pairing_button_text));
                    ((WizardPresenter) WizardViewActivity.this.getPresenter()).connectToZowi(WizardViewActivity.this.connectedZowiDeviceAddress);
                }
            });
        }
        this.setNameButton = (Button) findResolvedView("wizard_set_name_button", R.id.wizard_set_name_button);
        if (this.setNameButton != null) {
            this.setNameButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.wizard.WizardViewActivity.7
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    if (WizardViewActivity.this.nameEditText != null) {
                        ((WizardPresenter) WizardViewActivity.this.getPresenter()).changeZowiName(WizardViewActivity.this.nameEditText.getText().toString(), WizardViewActivity.this.connectedZowiDeviceAddress);
                    }
                }
            });
        }
        this.searchingProgressBar = (ProgressBar) findResolvedView("wizard_searching_progress_bar", R.id.wizard_searching_progress_bar);
        WizardPagerAdapter adapter = new WizardPagerAdapter();
        if (this.viewPager != null) {
            this.viewPager.setAdapter(adapter);
        }
        setUpTelevisionNavigation();
    }

    // Smart TV: todo el asistente se maneja con la cruceta. Los enlaces de texto reciben foco, las cajas
    // dejan de bloquearlo y cada página da el foco a su acción principal al aparecer.
    private void setUpTelevisionNavigation() {
        if (!edu.millanet.zowi.utils.DeviceUtils.isTelevision(this) || this.viewPager == null) {
            return;
        }
        edu.millanet.zowi.utils.TvFocus.allowFocusInsideBoxes(this.viewPager);
        edu.millanet.zowi.utils.TvFocus.makeFocusable(this.dismissWizardButton, this.retryDismissWizardButton);
        this.viewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                focusPrimaryAction(position);
            }
        });
        focusPrimaryAction(0);
    }

    private void focusPrimaryAction(int page) {
        if (!edu.millanet.zowi.utils.DeviceUtils.isTelevision(this)) {
            return;
        }
        View target = null;
        switch (page) {
            case WizardPagerAdapter.WizardPages.START_WIZARD:
                target = this.findZowisButton;
                break;
            case WizardPagerAdapter.WizardPages.PAIR:
                View list = findViewById(R.id.wizard_zowi_list);
                if (list instanceof ViewGroup && list.isShown() && ((ViewGroup) list).getChildCount() > 0) {
                    target = ((ViewGroup) list).getChildAt(0);
                } else {
                    target = this.connectToZowiButton;
                }
                break;
            case WizardPagerAdapter.WizardPages.CONNECTED:
                target = this.nameEditText != null ? this.nameEditText : this.setNameButton;
                break;
            default:
                break;
        }
        if (target == null) {
            // Páginas sin botones (buscando): que no quede el foco en un botón de la página anterior.
            View focused = getCurrentFocus();
            if (focused != null) {
                focused.clearFocus();
            }
            return;
        }
        edu.millanet.zowi.utils.TvFocus.focusWhenReady(target);
    }

    @Override // edu.millanet.zowi.views.BaseActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // edu.millanet.zowi.views.BaseActivity
    public WizardPresenter resolvePresenter() {
        WizardPresenter presenter = AndroidDependencyInjector.getInstance().provideWizardPresenter();
        WizardWireframe wireframe = AndroidDependencyInjector.getInstance().provideWizardWireframe(this);
        presenter.bindViewAndWireframe(this, wireframe);
        return presenter;
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void showSpinner() {
        if (this.searchingProgressBar != null) {
            this.searchingProgressBar.setVisibility(0);
        }
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void hideSpinner() {
        if (this.searchingProgressBar != null) {
            this.searchingProgressBar.setVisibility(4);
        }
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void showSearchingForZowis() {
        if (this.searchingWizardLayout != null) {
            this.searchingWizardLayout.setVisibility(0);
        }
        if (this.noZowisFoundWizardLayout != null) {
            this.noZowisFoundWizardLayout.setVisibility(8);
        }
        if (this.viewPager != null) {
            this.viewPager.setCurrentItem(1);
        }
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void showNoZowisFound() {
        if (this.searchingWizardLayout != null) {
            this.searchingWizardLayout.setVisibility(8);
        }
        if (this.noZowisFoundWizardLayout != null) {
            this.noZowisFoundWizardLayout.setVisibility(0);
        }
        edu.millanet.zowi.utils.TvFocus.focusWhenReady(this.retryFindZowisButton);
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void showZowiFound(String foundZowiDeviceAddress) {
        setFoundPageMode(false);
        this.connectedZowiDeviceAddress = foundZowiDeviceAddress;
        TextView macText = (TextView) findViewById(R.id.wizard_found_mac_text);
        if (macText != null) {
            macText.setText(getString(R.string.wizard_found_mac_text, foundZowiDeviceAddress));
        }
        if (this.viewPager != null) {
            this.viewPager.setCurrentItem(2);
        }
        focusPrimaryAction(WizardPagerAdapter.WizardPages.PAIR);
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void showSeveralZowisFound(java.util.List<edu.millanet.zowi.api.DeviceHandle> zowis) {
        setFoundPageMode(true);
        android.widget.LinearLayout list = (android.widget.LinearLayout) findViewById(R.id.wizard_zowi_list);
        if (list != null) {
            list.removeAllViews();
            int width = getResources().getDimensionPixelSize(R.dimen.makerbox_button_width) * 2;
            int height = getResources().getDimensionPixelSize(R.dimen.makerbox_button_height);
            int margin = getResources().getDimensionPixelSize(R.dimen.wizard_margin_bottom) / 2;
            for (final edu.millanet.zowi.api.DeviceHandle zowi : zowis) {
                edu.millanet.zowi.components.makerboxdialogs.MakerBoxButton row = new edu.millanet.zowi.components.makerboxdialogs.MakerBoxButton(this);
                String name = (zowi.getName() == null || zowi.getName().isEmpty()) ? "Zowi" : zowi.getName();
                row.setText(name + "  \u00b7  " + zowi.getAddress());
                row.setTextColor(getResources().getColor(R.color.white));
                row.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.maker_box_dialog_button_text_size));
                row.setBackgroundResource(R.drawable.maker_box_action_button_selector);
                row.setAllCaps(false);
                android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(width, height);
                params.setMargins(0, margin, 0, margin);
                row.setLayoutParams(params);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        showZowiFound(zowi.getAddress());
                    }
                });
                list.addView(row);
            }
        }
        if (this.viewPager != null) {
            this.viewPager.setCurrentItem(2);
        }
        focusPrimaryAction(WizardPagerAdapter.WizardPages.PAIR);
    }

    // true: lista para elegir entre varios Zowi; false: un solo Zowi con el botón de emparejar.
    private void setFoundPageMode(boolean choosing) {
        int single = choosing ? View.GONE : View.VISIBLE;
        int list = choosing ? View.VISIBLE : View.GONE;
        int[] singleViews = {R.id.wizard_found_image, R.id.wizard_found_buttons, R.id.wizard_found_mac_text};
        for (int id : singleViews) {
            View view = findViewById(id);
            if (view != null) {
                view.setVisibility(single);
            }
        }
        View scroll = findViewById(R.id.wizard_zowi_list_scroll);
        if (scroll != null) {
            scroll.setVisibility(list);
        }
        TextView title = (TextView) findViewById(R.id.wizard_found_title);
        TextView description = (TextView) findViewById(R.id.wizard_found_description);
        if (title != null) {
            title.setText(choosing ? R.string.wizard_choose_zowi_title : R.string.wizard_connecting_title_text);
        }
        if (description != null) {
            description.setText(choosing ? R.string.wizard_choose_zowi_description : R.string.wizard_connecting_description_text);
        }
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void showConnectionSuccessWithEditableName(String connectedZowiDeviceAddress) {
        this.connectedZowiDeviceAddress = connectedZowiDeviceAddress;
        if (this.viewPager != null) {
            this.viewPager.setCurrentItem(3);
        }
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void showConnectionError() {
        if (this.connectToZowiButton != null) {
            this.connectToZowiButton.setEnabled(true);
            this.connectToZowiButton.setText(getString(R.string.wizard_pair_button_text));
            edu.millanet.zowi.utils.TvFocus.focusWhenReady(this.connectToZowiButton);
        }
    }

    @Override // edu.millanet.zowi.views.wizard.WizardView
    public void showInvalidNameError() {
        this.eduBar.show(R.string.settings_change_zowi_name_invalid);
    }

    static class WizardPagerAdapter extends PagerAdapter {
        WizardPagerAdapter() {
        }

        static class WizardPages {
            public static final int CONNECTED = 3;
            public static final int PAIR = 2;
            public static final int SEARCH = 1;
            public static final int START_WIZARD = 0;

            WizardPages() {
            }
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public Object instantiateItem(ViewGroup collection, int position) {
            int resId = 0;
            switch (position) {
                case 0:
                    resId = resolvePageId(collection, "start_wizard_layout", R.id.start_wizard_layout);
                    break;
                case 1:
                    resId = resolvePageId(collection, "search_wizard_layout", R.id.search_wizard_layout);
                    break;
                case 2:
                    resId = resolvePageId(collection, "found_wizard_layout", R.id.found_wizard_layout);
                    break;
                case 3:
                    resId = resolvePageId(collection, "connected_wizard_layout", R.id.connected_wizard_layout);
                    break;
            }
            return collection.findViewById(resId);
        }

        private int resolvePageId(ViewGroup collection, String viewIdName, int fallbackViewId) {
            int viewId = collection.getResources().getIdentifier(viewIdName, "id", collection.getContext().getPackageName());
            return viewId != 0 ? viewId : fallbackViewId;
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public int getCount() {
            return 4;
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
}
