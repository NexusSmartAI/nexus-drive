/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.view;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.util.AttributeSet;

import java.util.ArrayList;
import java.util.List;

/** Only what is needed to measure, place and draw. */
public class View implements Drawable.Callback, KeyEvent.Callback {
    public static final int VISIBLE = 0;
    public static final int INVISIBLE = 4;
    public static final int GONE = 8;
    public static final int NO_ID = -1;
    private static final Handler LATER = new Handler();

    public interface OnClickListener {
        void onClick(View v);
    }

    public interface OnLongClickListener {
        boolean onLongClick(View v);
    }

    public static class MeasureSpec {
        public static final int UNSPECIFIED = 0;
        public static final int EXACTLY = 1 << 30;
        public static final int AT_MOST = 2 << 30;

        public static int makeMeasureSpec(int size, int mode) {
            return size & 0x3FFFFFFF | mode;
        }

        public static int getMode(int s) {
            return s & 0xC0000000;
        }

        public static int getSize(int s) {
            return s & 0x3FFFFFFF;
        }
    }

    protected int mPaddingLeft;
    protected int mPaddingTop;
    protected int mPaddingRight;
    protected int mPaddingBottom;
    private final Context context;
    private int left;
    private int top;
    private int right;
    private int bottom;
    private int wide;
    private int high;
    private int leastWidth;
    private int leastHeight;
    private int visibility;
    private float alpha = 1;
    private float moveX;
    private float moveY;
    private float turn;
    private float sizeX = 1;
    private float sizeY = 1;
    private boolean enabled = true;
    private boolean selected;
    private boolean pressed;
    private boolean activated;
    private boolean clickable;
    private boolean focusable;
    private boolean toOutline;
    private ViewOutlineProvider outliner;
    private Drawable background;
    private Drawable foreground;
    private CharSequence description;
    private Object tag;
    private int id = NO_ID;
    private ViewGroup.LayoutParams params;
    private OnClickListener click;
    private OnLongClickListener longClick;
    private ViewTreeObserver observer;
    /** Who asks for a layout while one is going on, else null. */
    private static List<View> late;
    /** Waits for a layout. */
    private boolean first = true;
    private boolean measured;
    /** Measured, but the children have not been placed since then. */
    private boolean unplaced;
    private int lastWide;
    private int lastHigh;
    ViewParent parent;

    public View(Context c) {
        context = c;
    }

    public View(Context c, AttributeSet a) {
        this(c);
    }

    public View(Context c, AttributeSet a, int style) {
        this(c);
    }

    public View(Context c, AttributeSet a, int style, int res) {
        this(c);
    }

    public final Context getContext() {
        return context;
    }

    public Resources getResources() {
        return context.getResources();
    }

    public Handler getHandler() {
        return LATER;
    }

    public final ViewParent getParent() {
        return parent;
    }

    public View getRootView() {
        View v = this;
        while (v.parent instanceof View) v = (View) v.parent;
        return v;
    }

    public ViewTreeObserver getViewTreeObserver() {
        if (observer == null) {
            try {
                java.lang.reflect.Constructor<ViewTreeObserver> c = ViewTreeObserver.class.getDeclaredConstructor();
                c.setAccessible(true);
                observer = c.newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return observer;
    }

    public boolean isAttachedToWindow() {
        return getRootView() instanceof screens.Decor;
    }

    void attach() {
        onAttachedToWindow();
    }

    void detach() {
        onDetachedFromWindow();
    }

    protected void onAttachedToWindow() {
    }

    protected void onDetachedFromWindow() {
    }

    protected void onFinishInflate() {
    }

    // ---- Values

    public int getId() {
        return id;
    }

    public void setId(int i) {
        id = i;
    }

    public Object getTag() {
        return tag;
    }

    public void setTag(Object o) {
        tag = o;
    }

    public CharSequence getContentDescription() {
        return description;
    }

    public void setContentDescription(CharSequence s) {
        description = s;
    }

    public int getVisibility() {
        return visibility;
    }

    public void setVisibility(int v) {
        boolean room = v != visibility && (v == GONE || visibility == GONE);
        visibility = v;
        if (room) requestLayout();
    }

    public boolean isShown() {
        for (View v = this; v != null; v = v.parent instanceof View ? (View) v.parent : null) if (v.visibility != VISIBLE) return false;
        return true;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean on) {
        enabled = on;
        refresh();
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean on) {
        selected = on;
        refresh();
    }

    public boolean isPressed() {
        return pressed;
    }

    public void setPressed(boolean on) {
        pressed = on;
        refresh();
    }

    public boolean isActivated() {
        return activated;
    }

    public void setActivated(boolean on) {
        activated = on;
        refresh();
    }

    public boolean isClickable() {
        return clickable;
    }

    public void setClickable(boolean on) {
        clickable = on;
    }

    public boolean isFocusable() {
        return focusable;
    }

    public void setFocusable(boolean on) {
        focusable = on;
    }

    public boolean isInEditMode() {
        return false;
    }

    public void setOnClickListener(OnClickListener l) {
        click = l;
        clickable |= l != null;
    }

    public void setOnLongClickListener(OnLongClickListener l) {
        longClick = l;
    }

    public boolean hasOnClickListeners() {
        return click != null;
    }

    public boolean performClick() {
        if (click != null) click.onClick(this);
        return click != null;
    }

    public boolean performLongClick() {
        return longClick != null && longClick.onLongClick(this);
    }

    public float getAlpha() {
        return alpha;
    }

    public void setAlpha(float a) {
        alpha = a;
    }

    public float getTranslationX() {
        return moveX;
    }

    public void setTranslationX(float v) {
        moveX = v;
    }

    public float getTranslationY() {
        return moveY;
    }

    public void setTranslationY(float v) {
        moveY = v;
    }

    public float getRotation() {
        return turn;
    }

    public void setRotation(float v) {
        turn = v;
    }

    public float getScaleX() {
        return sizeX;
    }

    public void setScaleX(float v) {
        sizeX = v;
    }

    public float getScaleY() {
        return sizeY;
    }

    public void setScaleY(float v) {
        sizeY = v;
    }

    /** Every movement is at its end at once. */
    public ViewPropertyAnimator animate() {
        return new ViewPropertyAnimator(this);
    }

    public void setClipToOutline(boolean on) {
        toOutline = on;
    }

    public void setOutlineProvider(ViewOutlineProvider p) {
        outliner = p;
    }

    public Drawable getBackground() {
        return background;
    }

    public void setBackground(Drawable d) {
        background = d;
        refresh();
    }

    public void setBackgroundColor(int c) {
        setBackground(new ColorDrawable(c));
    }

    public void setBackgroundTintList(ColorStateList c) {
        if (background != null) background.setTintList(c);
    }

    public Drawable getForeground() {
        return foreground;
    }

    public void setForeground(Drawable d) {
        foreground = d;
        refresh();
    }

    public int[] getDrawableState() {
        int[] s = new int[5];
        int n = 0;
        if (enabled) s[n++] = android.R.attr.state_enabled;
        if (selected) s[n++] = android.R.attr.state_selected;
        if (pressed) s[n++] = android.R.attr.state_pressed;
        if (activated) s[n++] = android.R.attr.state_activated;
        return java.util.Arrays.copyOf(s, n);
    }

    private void refresh() {
        if (background != null) background.setState(getDrawableState());
        if (foreground != null) foreground.setState(getDrawableState());
        drawableStateChanged();
    }

    public void refreshDrawableState() {
        refresh();
    }

    protected void drawableStateChanged() {
    }

    // ---- Later

    public boolean post(Runnable r) {
        return LATER.post(r);
    }

    public boolean postDelayed(Runnable r, long ms) {
        return LATER.postDelayed(r, ms);
    }

    public void postOnAnimation(Runnable r) {
        LATER.post(r);
    }

    public boolean removeCallbacks(Runnable r) {
        LATER.removeCallbacks(r);
        return true;
    }

    public void invalidate() {
        onInvalidated(this);
    }

    public void invalidate(int l, int t, int r, int b) {
        invalidate();
    }

    public void invalidate(Rect r) {
        invalidate();
    }

    public void postInvalidate() {
    }

    public void postInvalidateOnAnimation() {
    }

    private void onInvalidated(View v) {
        if (parent instanceof ViewGroup) ((ViewGroup) parent).onDescendantInvalidated(v, v);
    }

    @Override
    public void invalidateDrawable(Drawable d) {
    }

    @Override
    public void scheduleDrawable(Drawable d, Runnable r, long when) {
    }

    @Override
    public void unscheduleDrawable(Drawable d, Runnable r) {
    }

    // ---- Size and place

    public ViewGroup.LayoutParams getLayoutParams() {
        return params;
    }

    public void setLayoutParams(ViewGroup.LayoutParams p) {
        params = p;
        requestLayout();
    }

    public void requestLayout() {
        if (late != null) late.add(this);
        first = true;
        // As Android does, it ends at a parent that waits already.
        for (View v = above(); v != null && !v.first; v = v.above()) v.first = true;
    }

    private View above() {
        return parent instanceof View ? (View) parent : null;
    }

    private boolean gone() {
        for (View v = this; v != null; v = v.above()) if (v.visibility == GONE) return true;
        return false;
    }

    /** Measures and places a whole window as ViewRootImpl of Android 9: who asks while views are placed gets a second round. */
    public static void place(View root, int w, int h) {
        List<View> again = round(root, w, h);
        if (again.isEmpty()) return;
        for (View v : again) v.requestLayout();
        // Who asks in the second round has to wait for the next picture.
        for (View v : round(root, w, h)) v.requestLayout();
    }

    /** @return who still waits */
    private static List<View> round(View root, int w, int h) {
        root.measure(w, h);
        late = new ArrayList<>();
        root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
        List<View> asked = late;
        late = null;
        List<View> waiting = new ArrayList<>();
        for (View v : asked) if (v.first && !v.gone()) waiting.add(v);
        for (View asker : asked) for (View v = asker; v != null && v.first; v = v.above()) v.first = false;
        return waiting;
    }

    public void forceLayout() {
        first = true;
    }

    public boolean isLayoutRequested() {
        return first;
    }

    public void setPadding(int l, int t, int r, int b) {
        mPaddingLeft = l;
        mPaddingTop = t;
        mPaddingRight = r;
        mPaddingBottom = b;
        requestLayout();
    }

    public void setPaddingRelative(int l, int t, int r, int b) {
        setPadding(l, t, r, b);
    }

    public int getPaddingLeft() {
        return mPaddingLeft;
    }

    public int getPaddingTop() {
        return mPaddingTop;
    }

    public int getPaddingRight() {
        return mPaddingRight;
    }

    public int getPaddingBottom() {
        return mPaddingBottom;
    }

    public int getPaddingStart() {
        return mPaddingLeft;
    }

    public int getPaddingEnd() {
        return mPaddingRight;
    }

    public void setMinimumWidth(int w) {
        leastWidth = w;
        requestLayout();
    }

    public void setMinimumHeight(int h) {
        leastHeight = h;
        requestLayout();
    }

    public int getMinimumHeight() {
        return leastHeight;
    }

    protected int getSuggestedMinimumWidth() {
        return Math.max(leastWidth, background == null ? 0 : background.getMinimumWidth());
    }

    protected int getSuggestedMinimumHeight() {
        return Math.max(leastHeight, background == null ? 0 : background.getMinimumHeight());
    }

    /** As Android 9: a view that waits for nothing and keeps its size is skipped with all its children. */
    public final void measure(int w, int h) {
        boolean exactly = MeasureSpec.getMode(w) == MeasureSpec.EXACTLY && MeasureSpec.getMode(h) == MeasureSpec.EXACTLY;
        boolean sameSize = wide == MeasureSpec.getSize(w) && high == MeasureSpec.getSize(h);
        boolean sameSpecs = measured && w == lastWide && h == lastHigh;
        if (first || !sameSpecs && !(measured && exactly && sameSize)) {
            onMeasure(w, h);
            unplaced = true;
        }
        measured = true;
        lastWide = w;
        lastHigh = h;
    }

    protected void onMeasure(int w, int h) {
        setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), w), getDefaultSize(getSuggestedMinimumHeight(), h));
    }

    protected final void setMeasuredDimension(int w, int h) {
        wide = w;
        high = h;
    }

    public final int getMeasuredWidth() {
        return wide;
    }

    public final int getMeasuredHeight() {
        return high;
    }

    public final int getMeasuredState() {
        return 0;
    }

    public static int getDefaultSize(int size, int spec) {
        return MeasureSpec.getMode(spec) == MeasureSpec.UNSPECIFIED ? size : MeasureSpec.getSize(spec);
    }

    public static int resolveSize(int size, int spec) {
        int mode = MeasureSpec.getMode(spec);
        if (mode == MeasureSpec.EXACTLY) return MeasureSpec.getSize(spec);
        return mode == MeasureSpec.AT_MOST ? Math.min(size, MeasureSpec.getSize(spec)) : size;
    }

    public static int resolveSizeAndState(int size, int spec, int state) {
        return resolveSize(size, spec);
    }

    public void layout(int l, int t, int r, int b) {
        boolean changed = l != left || t != top || r != right || b != bottom;
        int w = getWidth();
        int h = getHeight();
        left = l;
        top = t;
        right = r;
        bottom = b;
        if (w != getWidth() || h != getHeight()) onSizeChanged(getWidth(), getHeight(), w, h);
        if (changed || unplaced) onLayout(changed, l, t, r, b);
        unplaced = false;
        first = false;
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
    }

    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
    }

    public final int getWidth() {
        return right - left;
    }

    public final int getHeight() {
        return bottom - top;
    }

    public final int getLeft() {
        return left;
    }

    public final int getTop() {
        return top;
    }

    public final int getRight() {
        return right;
    }

    public final int getBottom() {
        return bottom;
    }

    public float getX() {
        return left + moveX;
    }

    public float getY() {
        return top + moveY;
    }

    public final int getScrollX() {
        return 0;
    }

    public final int getScrollY() {
        return 0;
    }

    public void getLocationInWindow(int[] out) {
        out[0] = 0;
        out[1] = 0;
        for (View v = this; v.parent instanceof View; v = (View) v.parent) {
            out[0] += v.left;
            out[1] += v.top;
        }
    }

    public void getLocationOnScreen(int[] out) {
        getLocationInWindow(out);
    }

    public final boolean getGlobalVisibleRect(Rect r) {
        int[] at = new int[2];
        getLocationInWindow(at);
        r.set(at[0], at[1], at[0] + getWidth(), at[1] + getHeight());
        return isShown() && getWidth() > 0 && getHeight() > 0;
    }

    public boolean getLocalVisibleRect(Rect r) {
        r.set(0, 0, getWidth(), getHeight());
        return isShown();
    }

    // ---- Drawing

    public boolean isOpaque() {
        return false;
    }

    public void draw(Canvas c) {
        if (background != null) {
            background.setBounds(0, 0, getWidth(), getHeight());
            background.draw(c);
        }
        onDraw(c);
        dispatchDraw(c);
        if (foreground != null) {
            foreground.setBounds(0, 0, getWidth(), getHeight());
            foreground.draw(c);
        }
    }

    protected void onDraw(Canvas c) {
    }

    protected void dispatchDraw(Canvas c) {
    }

    /** As the parent sees it: at its place, moved, turned and clipped. */
    void drawAt(Canvas c, boolean clip) {
        if (alpha <= 0) return;
        int n = c.save();
        c.translate(left + moveX, top + moveY);
        c.rotate(turn, getWidth() / 2f, getHeight() / 2f);
        c.scale(sizeX, sizeY, getWidth() / 2f, getHeight() / 2f);
        if (alpha < 1) {
            Paint p = new Paint();
            p.setAlpha(Math.round(alpha * 255));
            c.saveLayer(null, p);
        }
        if (clip) c.clipRect(0, 0, getWidth(), getHeight());
        Outline o = new Outline();
        if (toOutline && outliner != null) outliner.getOutline(this, o);
        if (o.set) {
            Path p = new Path();
            p.addRoundRect(o.box, o.radius, o.radius, Path.Direction.CW);
            c.clipPath(p);
        }
        draw(c);
        c.restoreToCount(n);
    }
}
