package edu.millanet.zowi.components.makerboxdialogs;

import android.animation.Animator;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewPropertyAnimator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.RelativeLayout;
import java.util.ArrayList;
import edu.millanet.zowi.R;
import edu.millanet.zowi.utils.DeviceUtils;

/* JADX INFO: loaded from: classes.dex */
public class MakerBoxDialogScrollable extends RelativeLayout {
    private static final float SCREEN_HEIGHT_PIXELS = Resources.getSystem().getDisplayMetrics().heightPixels * 3;
    protected Button closeButton;
    protected MakerBox container;
    private boolean showCloseButton;

    public MakerBoxDialogScrollable(Context context) {
        super(context);
        this.showCloseButton = false;
        init(context, null, 0);
    }

    public MakerBoxDialogScrollable(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.showCloseButton = false;
        init(context, attrs, 0);
    }

    public MakerBoxDialogScrollable(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        this.showCloseButton = false;
        init(context, attrs, defStyleAttr);
    }

    @Override // android.view.ViewGroup
    public void addView(View child, int index, ViewGroup.LayoutParams params) {
        if (this.container == null) {
            super.addView(child, index, params);
        } else {
            this.container.addView(child, index, params);
        }
    }

    @Override // android.view.View
    public void setVisibility(final int visibility) {
        switch (visibility) {
            case 0:
                super.setVisibility(0);
                bringToFront();
                setAlpha(0.0f);
                this.container.setTranslationY(-SCREEN_HEIGHT_PIXELS);
                this.closeButton.setTranslationY(-SCREEN_HEIGHT_PIXELS);
                animate().alpha(1.0f).setDuration(400L).setStartDelay(100L);
                this.container.animate().translationY(0.0f).setStartDelay(400L).setDuration(250L).setInterpolator(new DecelerateInterpolator());
                this.closeButton.animate().translationY(0.0f).setStartDelay(400L).setDuration(250L).setInterpolator(new DecelerateInterpolator());
                focusFirstOptionOnTelevision();
                break;
            default:
                this.container.animate().setStartDelay(0L).translationY(-SCREEN_HEIGHT_PIXELS).setDuration(200L);
                this.closeButton.animate().setStartDelay(0L).translationY(-SCREEN_HEIGHT_PIXELS).setDuration(200L);
                final ViewPropertyAnimator hideAnimator = animate().alpha(0.0f).setStartDelay(150L).setDuration(200L);
                hideAnimator.setListener(new Animator.AnimatorListener() { // from class: edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialogScrollable.1
                    @Override // android.animation.Animator.AnimatorListener
                    public void onAnimationStart(Animator animator) {
                    }

                    @Override // android.animation.Animator.AnimatorListener
                    public void onAnimationEnd(Animator animator) {
                        hideAnimator.setListener(null);
                        MakerBoxDialogScrollable.super.setVisibility(visibility);
                    }

                    @Override // android.animation.Animator.AnimatorListener
                    public void onAnimationCancel(Animator animator) {
                        hideAnimator.setListener(null);
                        MakerBoxDialogScrollable.super.setVisibility(visibility);
                    }

                    @Override // android.animation.Animator.AnimatorListener
                    public void onAnimationRepeat(Animator animator) {
                        hideAnimator.setListener(null);
                        MakerBoxDialogScrollable.super.setVisibility(visibility);
                    }
                });
                break;
        }
    }

    /**
     * Smart TV: al abrir el diálogo el foco de la cruceta pasa a su primera opción (o al botón de
     * cerrar si no hay ninguna), para no tener que tocar y para que no se quede en lo de detrás.
     */
    private void focusFirstOptionOnTelevision() {
        if (!DeviceUtils.isTelevision(getContext())) {
            return;
        }
        scheduleFocusAttempt(750L, 8);
    }

    /** La rejilla se rellena después de abrir el diálogo, así que se reintenta hasta que haya opciones. */
    private void scheduleFocusAttempt(long delay, final int attemptsLeft) {
        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (getVisibility() != View.VISIBLE) {
                    return;
                }
                View option = findFirstOption(MakerBoxDialogScrollable.this);
                if (option != null && option.requestFocusFromTouch()) {
                    return;
                }
                if (attemptsLeft > 0) {
                    scheduleFocusAttempt(300L, attemptsLeft - 1);
                } else if (MakerBoxDialogScrollable.this.closeButton != null) {
                    MakerBoxDialogScrollable.this.closeButton.requestFocusFromTouch();
                }
            }
        }, delay);
    }

    private View findFirstOption(View root) {
        if (root instanceof edu.millanet.zowi.components.timeline.CommandTileView) {
            return root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findFirstOption(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** Smart TV: con el diálogo abierto, la cruceta no puede sacar el foco hacia lo que hay detrás. */
    @Override
    public View focusSearch(View focused, int direction) {
        View result = super.focusSearch(focused, direction);
        if (getVisibility() == View.VISIBLE && DeviceUtils.isTelevision(getContext())
                && focused != null && result != null && !isInsideDialog(result)) {
            return focused;
        }
        return result;
    }

    private boolean isInsideDialog(View view) {
        for (android.view.ViewParent parent = view.getParent(); parent != null; parent = parent.getParent()) {
            if (parent == this) {
                return true;
            }
        }
        return view == this;
    }

    private void init(Context context, AttributeSet attrs, int defStyle) {
        // Por encima de botones y barras con elevación.
        androidx.core.view.ViewCompat.setElevation(this, 100f * context.getResources().getDisplayMetrics().density);
        TypedArray a = context.getTheme().obtainStyledAttributes(attrs, R.styleable.MakerBoxDialog, 0, 0);
        try {
            this.showCloseButton = a.getBoolean(0, true);
            if (!isInEditMode()) {
                LayoutInflater.from(context).inflate(resolveLayoutId("component_makerbox_scrollable", R.layout.component_makerbox_scrollable), this);
                this.container = (MakerBox) findViewById(resolveViewId("makerbox_dialog_container", R.id.makerbox_dialog_container));
                this.closeButton = (Button) findViewById(resolveViewId("makerbox_dialog_close_button", R.id.makerbox_dialog_close_button));
                if (DeviceUtils.isTelevision(context) && this.container != null) {
                    // El layout bloquea el foco de lo que hay dentro; en Smart TV la cruceta tiene que poder entrar.
                    this.container.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
                }
                addListeners();
            }
            invalidateView();
        } finally {
            a.recycle();
        }
    }

    protected final int resolveLayoutId(String layoutName, int fallbackLayoutId) {
        int layoutId = getResources().getIdentifier(layoutName, "layout", getContext().getPackageName());
        return layoutId != 0 ? layoutId : fallbackLayoutId;
    }

    protected final int resolveViewId(String viewIdName, int fallbackViewId) {
        int viewId = getResources().getIdentifier(viewIdName, "id", getContext().getPackageName());
        return viewId != 0 ? viewId : fallbackViewId;
    }

    protected final View findResolvedView(String viewIdName, int fallbackViewId) {
        return findViewById(resolveViewId(viewIdName, fallbackViewId));
    }

    private void addListeners() {
        setOnTouchListener(new View.OnTouchListener() { // from class: edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialogScrollable.2
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                if (motionEvent.getAction() == MotionEvent.ACTION_UP && MakerBoxDialogScrollable.this.closeButton.getVisibility() == View.VISIBLE) {
                    int[] location = new int[2];
                    MakerBoxDialogScrollable.this.container.getLocationOnScreen(location);
                    float x = motionEvent.getRawX();
                    float y = motionEvent.getRawY();
                    boolean inside = x >= location[0] && x <= location[0] + MakerBoxDialogScrollable.this.container.getWidth()
                            && y >= location[1] && y <= location[1] + MakerBoxDialogScrollable.this.container.getHeight();
                    if (!inside) {
                        MakerBoxDialogScrollable.this.setVisibility(8);
                    }
                }
                return true;
            }
        });
        this.closeButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialogScrollable.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MakerBoxDialogScrollable.this.setVisibility(8);
            }
        });
    }

    private void invalidateView() {
        if (this.closeButton != null) {
            this.closeButton.setVisibility(this.showCloseButton ? 0 : 8);
        }
    }
}
