/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * The side tile: the 360 view first and the phone second, as pages with dots below them. In a wide tile both stand beside each
 * other. Each page has its drawing in a picture of its own, so a slide moves two finished pictures and draws nothing.
 * The window of a 360 app is parked on this tile. That app draws it above everything and takes the finger there, so as long as
 * it is open nobody can swipe here. For that time the rail has a key for the phone.
 */
@SuppressLint("ViewConstructor")
final class SidePlace extends ViewGroup implements Pages.Listener {
    /** Below the pages, with the dots in it, in dp. */
    static final int DOTS = 52;

    private final Pages pages;
    private final PageDots dots;
    private final Runnable seenChanged;
    private final Consumer<String> turned;
    private Palette palette;
    private List<WidgetCard> cards = Collections.emptyList();
    private final List<Page> views = new ArrayList<>();
    private boolean beside;

    /** See BigPlace. */
    SidePlace(Context c, Palette p, Runnable seenChanged, Consumer<String> turned) {
        super(c);
        palette = p;
        this.seenChanged = seenChanged;
        this.turned = turned;
        pages = new Pages(c, true, this);
        dots = new PageDots(c, p, () -> pages.turn(pages.next()));
        addView(pages);
        addView(dots);
    }

    void cards(List<WidgetCard> now) {
        if (now.equals(cards)) return;
        List<Page> next = new ArrayList<>();
        for (WidgetCard c : now) next.add(view(c));
        for (Page v : views) {
            if (!next.contains(v)) v.removeAllViews();
        }
        for (Page v : views) removeView(v);
        cards = now;
        views.clear();
        views.addAll(next);
        place();
    }

    /** @param on both cards at the same time, with a line between them */
    void beside(boolean on) {
        if (on == beside) return;
        beside = on;
        place();
    }

    /** The cards are in the pages or stand here themselves. */
    private void place() {
        boolean both = both();
        // Out of here first: Pages only takes a view that stands nowhere, and only its own children tell it when they change.
        for (Page v : views) {
            if (!both) removeView(v);
        }
        pages.set(both ? Collections.emptyList() : cards, both ? Collections.emptyList() : views);
        for (Page v : views) {
            if (!both) continue;
            v.setVisibility(VISIBLE);
            if (v.getParent() == null) addView(v);
        }
        dots.setVisibility(paged() ? VISIBLE : GONE);
        pageChanged();
        requestLayout();
    }

    private Page view(WidgetCard c) {
        for (Page v : views) {
            if (v.card == c) return v;
        }
        return new Page(getContext(), palette, c);
    }

    private boolean both() {
        return beside && cards.size() > 1;
    }

    private boolean paged() {
        return !beside && cards.size() > 1;
    }

    /** Only the line, for the picture behind the screen: the drawings of the cards are in their own. */
    Still still() {
        return both() ? (m, w, h) -> m.upright(w / 2f, 20 * m.dp, h - 40 * m.dp) : null;
    }

    /** The widget of this card has another drawing. */
    void stillChanged(WidgetCard c) {
        for (Page v : views) {
            if (v.card == c) v.drawing();
        }
    }

    void page(String ids) {
        pages.page(ids);
    }

    String id() {
        return pages.id();
    }

    boolean rests(WidgetCard c) {
        return both() || pages.rests(c);
    }

    void palette(Palette p) {
        palette = p;
        dots.palette(p);
        for (Page v : views) v.art.palette(p);
    }

    void trim(int level) {
        for (Page v : views) v.art.trim(level);
    }

    /** Home is seen again. */
    void wake() {
        for (Page v : views) v.art.wake();
    }

    @Override
    public void seenChanged() {
        seenChanged.run();
    }

    @Override
    public void pageChanged() {
        if (!paged()) return;
        CharSequence other = getContext().getString(cards.get(pages.next()).spec.titleRes);
        dots.show(cards.size(), pages.current(), other);
    }

    @Override
    public void turned(String id) {
        turned.accept(id);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        return pages.follow(e);
    }

    @Override
    @SuppressLint("ClickableViewAccessibility") // The dots do the same with a click.
    public boolean onTouchEvent(MotionEvent e) {
        pages.follow(e);
        return paged();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        int low = paged() ? Ui.dp(getContext(), DOTS) : 0;
        size(pages, w, h - low);
        size(dots, Math.min(w, Ui.dp(getContext(), PageDots.WIDE)), low);
        if (both()) {
            for (Page v : views) size(v, w / views.size(), h);
        }
    }

    private static void size(View v, int width, int height) {
        v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, width), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(0, height), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        pages.layout(0, 0, r - l, pages.getMeasuredHeight());
        int left = (r - l - dots.getMeasuredWidth()) / 2;
        dots.layout(left, b - t - dots.getMeasuredHeight(), left + dots.getMeasuredWidth(), b - t);
        if (!both()) return;
        int x = 0;
        for (Page v : views) {
            v.layout(x, 0, x + v.getMeasuredWidth(), b - t);
            x += v.getMeasuredWidth();
        }
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }

    /** One card with its drawing behind it. */
    private static final class Page extends FrameLayout {
        final WidgetCard card;
        final StillView art;

        Page(Context c, Palette p, WidgetCard card) {
            super(c);
            this.card = card;
            art = new StillView(c, Core.get(c).exec(), p, true);
            addView(art, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            addView(card, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            drawing();
        }

        void drawing() {
            Still s = card.still;
            art.still(s == null ? (m, w, h) -> { } : s);
        }
    }
}
