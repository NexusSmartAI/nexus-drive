/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.view;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;

import java.util.ArrayList;
import java.util.List;

public abstract class ViewGroup extends View implements ViewParent, ViewManager {
    public static class LayoutParams {
        public static final int MATCH_PARENT = -1;
        public static final int WRAP_CONTENT = -2;
        public int width;
        public int height;

        public LayoutParams(int w, int h) {
            width = w;
            height = h;
        }

        public LayoutParams(LayoutParams p) {
            // A class of android.jar gives null here.
            this(p == null ? MATCH_PARENT : p.width, p == null ? MATCH_PARENT : p.height);
        }
    }

    public static class MarginLayoutParams extends LayoutParams {
        public int leftMargin;
        public int topMargin;
        public int rightMargin;
        public int bottomMargin;

        public MarginLayoutParams(int w, int h) {
            super(w, h);
        }

        public MarginLayoutParams(LayoutParams p) {
            super(p);
            if (p instanceof MarginLayoutParams) {
                MarginLayoutParams m = (MarginLayoutParams) p;
                setMargins(m.leftMargin, m.topMargin, m.rightMargin, m.bottomMargin);
            }
        }

        public MarginLayoutParams(MarginLayoutParams p) {
            this((LayoutParams) p);
        }

        public void setMargins(int l, int t, int r, int b) {
            leftMargin = l;
            topMargin = t;
            rightMargin = r;
            bottomMargin = b;
        }

        public void setMarginStart(int v) {
            leftMargin = v;
        }

        public void setMarginEnd(int v) {
            rightMargin = v;
        }
    }

    private final List<View> children = new ArrayList<>();
    private boolean clipChildren = true;

    public ViewGroup(Context c) {
        super(c);
    }

    public ViewGroup(Context c, AttributeSet a) {
        super(c);
    }

    public ViewGroup(Context c, AttributeSet a, int style) {
        super(c);
    }

    public ViewGroup(Context c, AttributeSet a, int style, int res) {
        super(c);
    }

    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(-2, -2);
    }

    protected LayoutParams generateLayoutParams(LayoutParams p) {
        return p;
    }

    protected boolean checkLayoutParams(LayoutParams p) {
        return p != null;
    }

    public void addView(View v) {
        addView(v, -1);
    }

    public void addView(View v, int at) {
        addView(v, at, v.getLayoutParams() != null ? v.getLayoutParams() : generateDefaultLayoutParams());
    }

    public void addView(View v, int w, int h) {
        LayoutParams p = generateDefaultLayoutParams();
        p.width = w;
        p.height = h;
        addView(v, -1, p);
    }

    @Override
    public void addView(View v, LayoutParams p) {
        addView(v, -1, p);
    }

    public void addView(View v, int at, LayoutParams p) {
        if (v.parent != null) throw new IllegalStateException("The specified child already has a parent.");
        v.setLayoutParams(checkLayoutParams(p) ? p : generateLayoutParams(p));
        v.parent = this;
        children.add(at < 0 ? children.size() : at, v);
        requestLayout();
        if (isAttachedToWindow()) v.attach();
        onViewAdded(v);
    }

    public void onViewAdded(View v) {
    }

    @Override
    void attach() {
        super.attach();
        for (View v : new ArrayList<>(children)) v.attach();
    }

    @Override
    void detach() {
        for (View v : new ArrayList<>(children)) v.detach();
        super.detach();
    }

    @Override
    public void removeView(View v) {
        if (!children.remove(v)) return;
        if (isAttachedToWindow()) v.detach();
        v.parent = null;
        requestLayout();
    }

    public void removeViewAt(int i) {
        removeView(children.get(i));
    }

    public void removeAllViews() {
        while (!children.isEmpty()) removeViewAt(children.size() - 1);
    }

    public void removeViews(int from, int count) {
        for (int i = 0; i < count; i++) removeViewAt(from);
    }

    @Override
    public void updateViewLayout(View v, LayoutParams p) {
        v.setLayoutParams(p);
    }

    public int getChildCount() {
        return children.size();
    }

    public View getChildAt(int i) {
        return i < 0 || i >= children.size() ? null : children.get(i);
    }

    public int indexOfChild(View v) {
        return children.indexOf(v);
    }

    public void bringChildToFront(View v) {
        if (children.remove(v)) children.add(v);
        requestLayout();
    }

    public void setClipChildren(boolean on) {
        clipChildren = on;
    }

    public void onDescendantInvalidated(View child, View target) {
        if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).onDescendantInvalidated(this, target);
    }

    @Override
    protected abstract void onLayout(boolean changed, int l, int t, int r, int b);

    public static int getChildMeasureSpec(int spec, int padding, int wanted) {
        int mode = MeasureSpec.getMode(spec);
        int size = Math.max(0, MeasureSpec.getSize(spec) - padding);
        if (wanted >= 0) return MeasureSpec.makeMeasureSpec(wanted, MeasureSpec.EXACTLY);
        if (mode == MeasureSpec.UNSPECIFIED) return MeasureSpec.makeMeasureSpec(size, mode);
        return MeasureSpec.makeMeasureSpec(size, wanted == LayoutParams.MATCH_PARENT ? mode : MeasureSpec.AT_MOST);
    }

    protected void measureChild(View v, int w, int h) {
        LayoutParams p = v.getLayoutParams();
        v.measure(getChildMeasureSpec(w, getPaddingLeft() + getPaddingRight(), p.width),
                getChildMeasureSpec(h, getPaddingTop() + getPaddingBottom(), p.height));
    }

    protected void measureChildren(int w, int h) {
        for (View v : children) if (v.getVisibility() != GONE) measureChild(v, w, h);
    }

    protected void measureChildWithMargins(View v, int w, int usedW, int h, int usedH) {
        MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        v.measure(getChildMeasureSpec(w, getPaddingLeft() + getPaddingRight() + p.leftMargin + p.rightMargin + usedW, p.width),
                getChildMeasureSpec(h, getPaddingTop() + getPaddingBottom() + p.topMargin + p.bottomMargin + usedH, p.height));
    }

    @Override
    protected void dispatchDraw(Canvas c) {
        for (View v : new ArrayList<>(children)) drawChild(c, v, 0);
    }

    protected boolean drawChild(Canvas c, View v, long time) {
        if (v.getVisibility() == VISIBLE) v.drawAt(c, clipChildren);
        return false;
    }
}
