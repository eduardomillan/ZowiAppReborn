package edu.millanet.zowi.components.makerboxdialogs;

import android.animation.Animator;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewPropertyAnimator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import edu.millanet.zowi.R;

/* JADX INFO: loaded from: classes.dex */
public class MakerBoxDialog extends RelativeLayout {
    private static final float SCREEN_HEIGHT_PIXELS = Resources.getSystem().getDisplayMetrics().heightPixels;
    protected ImageView centerTopImageView;
    protected Button closeButton;
    protected MakerBox container;
    private boolean showCloseButton;

    public MakerBoxDialog(Context context) {
        super(context);
        this.showCloseButton = false;
        init(context, null, 0);
    }

    public MakerBoxDialog(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.showCloseButton = false;
        init(context, attrs, 0);
    }

    public MakerBoxDialog(Context context, AttributeSet attrs, int defStyleAttr) {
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
                this.centerTopImageView.setTranslationY(-SCREEN_HEIGHT_PIXELS);
                animate().alpha(1.0f).setDuration(400L).setStartDelay(100L);
                this.container.animate().translationY(0.0f).setStartDelay(400L).setDuration(250L).setInterpolator(new DecelerateInterpolator());
                this.closeButton.animate().translationY(0.0f).setStartDelay(400L).setDuration(250L).setInterpolator(new DecelerateInterpolator());
                this.centerTopImageView.animate().translationY(0.0f).setStartDelay(400L).setDuration(250L).setInterpolator(new DecelerateInterpolator());
                break;
            default:
                this.container.animate().setStartDelay(0L).translationY(-SCREEN_HEIGHT_PIXELS).setDuration(200L);
                this.closeButton.animate().setStartDelay(0L).translationY(-SCREEN_HEIGHT_PIXELS).setDuration(200L);
                this.centerTopImageView.animate().setStartDelay(0L).translationY(-SCREEN_HEIGHT_PIXELS).setDuration(200L);
                final ViewPropertyAnimator hideAnimator = animate().alpha(0.0f).setStartDelay(150L).setDuration(200L);
                hideAnimator.setListener(new Animator.AnimatorListener() { // from class: edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialog.1
                    @Override // android.animation.Animator.AnimatorListener
                    public void onAnimationStart(Animator animator) {
                    }

                    @Override // android.animation.Animator.AnimatorListener
                    public void onAnimationEnd(Animator animator) {
                        hideAnimator.setListener(null);
                        MakerBoxDialog.super.setVisibility(visibility);
                    }

                    @Override // android.animation.Animator.AnimatorListener
                    public void onAnimationCancel(Animator animator) {
                        hideAnimator.setListener(null);
                        MakerBoxDialog.super.setVisibility(visibility);
                    }

                    @Override // android.animation.Animator.AnimatorListener
                    public void onAnimationRepeat(Animator animator) {
                        hideAnimator.setListener(null);
                        MakerBoxDialog.super.setVisibility(visibility);
                    }
                });
                break;
        }
    }

    private boolean isHelpDialog() {
        if (getId() == View.NO_ID) {
            return false;
        }
        try {
            return getResources().getResourceEntryName(getId()).endsWith("how_to_play_layout");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }

    public void showCloseButton(boolean showCloseButton) {
        this.closeButton.setVisibility(showCloseButton ? 0 : 8);
    }

    private void init(Context context, AttributeSet attrs, int defStyle) {
        // Niveles de apilado: contenido 0, diálogos 100dp, bloque de notificaciones (barra de
        // estado y ventana de logro, ver component_notification) 200dp y diálogos de ayuda
        // ("*_how_to_play_layout") 300dp, que quedan por encima de todo.
        androidx.core.view.ViewCompat.setElevation(this,
                (isHelpDialog() ? 300f : 100f) * context.getResources().getDisplayMetrics().density);
        TypedArray a = context.getTheme().obtainStyledAttributes(attrs, R.styleable.MakerBoxDialog, 0, 0);
        try {
            this.showCloseButton = a.getBoolean(0, getClass() == MakerBoxDialog.class);
            if (!isInEditMode()) {
                LayoutInflater.from(context).inflate(resolveLayoutId("component_makerbox", R.layout.component_makerbox), this);
                this.container = (MakerBox) findViewById(resolveViewId("makerbox_dialog_container", R.id.makerbox_dialog_container));
                this.closeButton = (Button) findViewById(resolveViewId("makerbox_dialog_close_button", R.id.makerbox_dialog_close_button));
                this.centerTopImageView = (ImageView) findViewById(resolveViewId("makerbox_dialog_center_top_imageview", R.id.makerbox_dialog_center_top_imageview));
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

    protected final int resolveAnimId(String animName, int fallbackAnimId) {
        int animId = getResources().getIdentifier(animName, "anim", getContext().getPackageName());
        return animId != 0 ? animId : fallbackAnimId;
    }

    protected final View findResolvedView(String viewIdName, int fallbackViewId) {
        return findViewById(resolveViewId(viewIdName, fallbackViewId));
    }

    private void addListeners() {
        setOnTouchListener(new View.OnTouchListener() { // from class: edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialog.2
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                if (motionEvent.getAction() == MotionEvent.ACTION_UP && MakerBoxDialog.this.closeButton.getVisibility() == View.VISIBLE) {
                    int[] location = new int[2];
                    MakerBoxDialog.this.container.getLocationOnScreen(location);
                    float x = motionEvent.getRawX();
                    float y = motionEvent.getRawY();
                    boolean inside = x >= location[0] && x <= location[0] + MakerBoxDialog.this.container.getWidth()
                            && y >= location[1] && y <= location[1] + MakerBoxDialog.this.container.getHeight();
                    if (!inside) {
                        MakerBoxDialog.this.setVisibility(8);
                    }
                }
                return true;
            }
        });
        this.closeButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialog.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MakerBoxDialog.this.setVisibility(8);
            }
        });
    }

    public void setCenterTopImageViewDrawable(Drawable drawable) {
        this.centerTopImageView.setImageDrawable(drawable);
    }

    private void invalidateView() {
        if (this.closeButton != null) {
            this.closeButton.setVisibility(this.showCloseButton ? 0 : 8);
        }
    }
}
