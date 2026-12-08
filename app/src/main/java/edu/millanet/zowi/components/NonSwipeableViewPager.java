package edu.millanet.zowi.components;

import android.content.Context;
import androidx.viewpager.widget.ViewPager;
import android.util.AttributeSet;
import android.view.MotionEvent;

/* JADX INFO: loaded from: classes.dex */
public class NonSwipeableViewPager extends ViewPager {
    public NonSwipeableViewPager(Context context) {
        super(context);
    }

    public NonSwipeableViewPager(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override // androidx.viewpager.widget.ViewPager, android.view.ViewGroup
    public boolean onInterceptTouchEvent(MotionEvent event) {
        return false;
    }

    @Override // androidx.viewpager.widget.ViewPager, android.view.View
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }

    // Sin esto, izquierda/derecha del mando cambian de página solas cuando no hay nada más a que
    // saltar. Las páginas solo cambian por código; el foco se mueve con la navegación normal.
    @Override // androidx.viewpager.widget.ViewPager
    public boolean arrowScroll(int direction) {
        return false;
    }
}
