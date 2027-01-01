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
import android.widget.LinearLayout;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * The big place of the home screen: Radar and the map as pages, with their names one above the other at the side of the menu. A
 * swipe to the side or a tap on a name turns the page. With one card there are no names.
 * Radar draws on a surface that lies below our window and is seen through a hole in it. Such a hole does not slide well: Android
 * moves it later than the rest, and the map would be missing there. So before a page moves, both widgets are hidden, which
 * gives the surface back; the new one is shown when its page has arrived.
 */
@SuppressLint("ViewConstructor")
final class BigPlace extends ViewGroup implements Pages.Listener {
    /** Corners of the field with the page, in dp. */
    static final int CARD_RADIUS = 12;
    private static final int NAMES_RADIUS = 14;

    /** How high the strips are that lie over the upper and the lower edge of the page, in dp. */
    private static final int STRIP = 14;

    private final LinearLayout names;
    private final Pages pages;
    /**
     * The shadow of the edge of the sunken field, which must lie over the page. Only two strips: where a view lies above it,
     * Android has to mix the picture of Radar with our window, and these strips also give that picture its round corners.
     */
    private final StillView upper;
    private final StillView lower;
    private final RadarNews news;
    private Cancel listening = Cancel.NONE;
    private final Runnable seenChanged;
    private final Consumer<String> turned;
    private Palette palette;
    private List<WidgetCard> cards = Collections.emptyList();
    /** The menu is at the right, so the names are too. */
    private boolean right;
    /** Of the page, for which the strips are drawn. */
    private int edgeHeight;

    /**
     * @param seenChanged after this rests() has other answers
     * @param turned      gets the widget ID of a page that the user has chosen
     */
    BigPlace(Context c, Palette p, Runnable seenChanged, Consumer<String> turned) {
        super(c);
        palette = p;
        this.seenChanged = seenChanged;
        this.turned = turned;
        names = new LinearLayout(c);
        names.setOrientation(LinearLayout.VERTICAL);
        pages = new Pages(c, false, this);
        addView(pages);
        addView(names);
        Core core = Core.get(c);
        news = core.radarNews();
        upper = new StillView(c, core.exec(), p, true);
        lower = new StillView(c, core.exec(), p, true);
        addView(upper);
        addView(lower);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        listening = news.listen(this::markName);
        markName();
    }

    @Override
    protected void onDetachedFromWindow() {
        listening.cancel();
        listening = Cancel.NONE;
        super.onDetachedFromWindow();
    }

    /** Whether a widget with this ID is one of the pages. */
    static boolean holds(String id) {
        return id.equals(WidgetSpec.RADAR) || id.equals(WidgetSpec.MAP);
    }

    /** Where names and page go in a tile of this size. */
    BigPlan plan(int width, int height) {
        return new BigPlan(width, height, getResources().getDisplayMetrics().density, cards.size() > 1, right);
    }

    /** The two sunken fields, for the picture behind the screen. */
    Still still() {
        boolean two = cards.size() > 1;
        boolean mirrored = right;
        return (m, w, h) -> {
            BigPlan at = new BigPlan(w, h, m.dp, two, mirrored);
            HomePlan.Box n = at.names;
            if (n != null) m.well(n.left, n.top, n.width, n.height, NAMES_RADIUS * m.dp);
            HomePlan.Box p = at.page;
            float radius = CARD_RADIUS * m.dp;
            m.rect(p.left, p.top, p.width, p.height, radius, Material.down(p.top, p.bottom(), m.p.screen0, m.p.screen1));
            m.wellEdge(p.left, p.top, p.width, p.height, radius, Material.INNER);
        };
    }

    /** Takes over the pages. The present one stays when it is still there. */
    void cards(List<WidgetCard> now, boolean right) {
        if (right != this.right) {
            this.right = right;
            requestLayout();
        }
        if (now.equals(cards)) return;
        cards = now;
        pages.set(now, now);
        drawNames();
    }

    /** See Pages. */
    void page(String ids) {
        pages.page(ids);
    }

    String id() {
        return pages.id();
    }

    void palette(Palette p) {
        palette = p;
        upper.palette(p);
        lower.palette(p);
        drawNames();
    }

    /** Whether this is the page that is seen, and it does not move. */
    boolean rests(WidgetCard c) {
        return pages.rests(c);
    }

    @Override
    public void seenChanged() {
        seenChanged.run();
    }

    @Override
    public void pageChanged() {
        markName();
    }

    @Override
    public void turned(String id) {
        turned.accept(id);
    }

    private void drawNames() {
        names.removeAllViews();
        names.setVisibility(cards.size() > 1 ? VISIBLE : GONE);
        if (cards.size() < 2) return;
        Context c = getContext();
        for (int i = 0; i < cards.size(); i++) {
            int page = i;
            WidgetSpec spec = cards.get(i).spec;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1);
            names.addView(new PageName(c, palette, spec.iconRes, spec.titleRes, i == 0, i == cards.size() - 1,
                    () -> pages.turn(page)), lp);
        }
        markName();
    }

    private void markName() {
        // While the pages change, the names may still be the old ones.
        for (int i = 0; i < Math.min(names.getChildCount(), cards.size()); i++) {
            boolean off = cards.get(i).spec.id.equals(WidgetSpec.RADAR) && !news.watching();
            ((PageName) names.getChildAt(i)).state(i == pages.current(), off);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        return pages.follow(e);
    }

    @Override
    @SuppressLint("ClickableViewAccessibility") // The names do the same with a click.
    public boolean onTouchEvent(MotionEvent e) {
        pages.follow(e);
        return cards.size() > 1;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        BigPlan at = plan(w, h);
        if (at.names != null) size(names, at.names.width, at.names.height);
        size(pages, at.page.width, at.page.height);
        int strip = Ui.dp(getContext(), STRIP);
        size(upper, at.page.width, strip);
        size(lower, at.page.width, strip);
    }

    private static void size(View v, int width, int height) {
        v.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        BigPlan at = plan(r - l, b - t);
        if (at.names != null) names.layout(at.names.left, at.names.top, at.names.right(), at.names.bottom());
        HomePlan.Box p = at.page;
        pages.layout(p.left, p.top, p.right(), p.bottom());
        if (edgeHeight != p.height) {
            edgeHeight = p.height;
            upper.still(edge(edgeHeight, 0));
            lower.still(edge(edgeHeight, edgeHeight - lower.getMeasuredHeight()));
        }
        upper.layout(p.left, p.top, p.right(), p.top + upper.getMeasuredHeight());
        lower.layout(p.left, p.bottom() - lower.getMeasuredHeight(), p.right(), p.bottom());
    }

    /** @param from the strip shows the field from here on, in pixels */
    private static Still edge(int height, int from) {
        return (m, w, h) -> {
            m.canvas.translate(0, -from);
            m.wellEdge(0, 0, w, height, CARD_RADIUS * m.dp, Material.INNER);
        };
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }
}
