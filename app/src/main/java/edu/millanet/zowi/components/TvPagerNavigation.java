package edu.millanet.zowi.components;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.RelativeLayout;
import androidx.core.view.ViewCompat;
import androidx.viewpager.widget.ViewPager;
import edu.millanet.zowi.R;
import edu.millanet.zowi.utils.DeviceUtils;

/**
 * Smart TV: cambiar de página sin tener que arrastrar. Pone una flecha a cada lado del
 * {@link ViewPager} (la izquierda se oculta en la primera página y la derecha en la última).
 * En móviles y tablets no hace nada: se sigue deslizando con el dedo.
 */
public final class TvPagerNavigation {
    private static final int BUTTON_SIZE_DP = 72;
    private static final int MARGIN_DP = 16;
    private static final int ELEVATION_DP = 24;

    private TvPagerNavigation() {
    }

    public static void attach(final ViewPager pager) {
        if (pager == null || !DeviceUtils.isTelevision(pager.getContext())
                || !(pager.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup root = (ViewGroup) pager.getParent();
        final ImageButton previous = createButton(pager.getContext(), R.drawable.ic_pager_left, R.string.pager_previous_page);
        final ImageButton next = createButton(pager.getContext(), R.drawable.ic_pager_right, R.string.pager_next_page);
        root.addView(previous, layoutParams(root, true));
        root.addView(next, layoutParams(root, false));
        previous.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                pager.setCurrentItem(pager.getCurrentItem() - 1, true);
            }
        });
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                pager.setCurrentItem(pager.getCurrentItem() + 1, true);
            }
        });
        final Runnable refresh = new Runnable() {
            @Override
            public void run() {
                int count = pager.getAdapter() != null ? pager.getAdapter().getCount() : 0;
                previous.setVisibility(pager.getCurrentItem() > 0 ? View.VISIBLE : View.GONE);
                next.setVisibility(pager.getCurrentItem() < count - 1 ? View.VISIBLE : View.GONE);
            }
        };
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                refresh.run();
            }
        });
        refresh.run();
    }

    private static ImageButton createButton(Context context, int icon, int description) {
        ImageButton button = new ImageButton(context);
        button.setImageResource(icon);
        button.setBackgroundResource(R.drawable.tv_pager_button_background);
        button.setContentDescription(context.getString(description));
        button.setScaleType(ImageButton.ScaleType.CENTER_INSIDE);
        float density = context.getResources().getDisplayMetrics().density;
        ViewCompat.setElevation(button, ELEVATION_DP * density);
        return button;
    }

    private static ViewGroup.LayoutParams layoutParams(ViewGroup root, boolean left) {
        float density = root.getResources().getDisplayMetrics().density;
        int size = (int) (BUTTON_SIZE_DP * density);
        int margin = (int) (MARGIN_DP * density);
        if (root instanceof RelativeLayout) {
            RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(size, size);
            params.addRule(left ? RelativeLayout.ALIGN_PARENT_LEFT : RelativeLayout.ALIGN_PARENT_RIGHT);
            params.addRule(RelativeLayout.CENTER_VERTICAL);
            if (left) {
                params.leftMargin = margin;
            } else {
                params.rightMargin = margin;
            }
            return params;
        }
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size,
                (left ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL);
        params.leftMargin = left ? margin : 0;
        params.rightMargin = left ? 0 : margin;
        return params;
    }
}
