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
import android.view.animation.DecelerateInterpolator;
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
 * The big place of the home screen: one card after the other as pages, with their names above. A swipe to the side or a tap
 * on a name turns the page. With one card there are no names.
 * Radar draws on a surface that lies below our window and is seen through a hole in it. Such a hole does not slide well: Android
 * moves it later than the rest, and the map would be missing there. So before a page moves, both widgets are hidden, which
 * gives the surface back; the new one is shown when its page has arrived.
 */
@SuppressLint("ViewConstructor")
final class BigPlace extends ViewGroup {
    private static final long SLIDE_MS = 180;
    /** Between the names and the card, in dp. It belongs to the names as a place for the finger. */
    private static final int BELOW_NAMES = 10;
    /** From the edge of the tile to the sunken fields, in dp. */
    private static final int INSET = 10;
    /** Corners of the field with the page, in dp. */
    static final int CARD_RADIUS = 12;
    private static final int NAMES_RADIUS = 13;

    /** How high the strips are that lie over the upper and the lower edge of the page, in dp. */
    private static final int STRIP = 14;

    private final LinearLayout names;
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
    private final int least;
    private Palette palette;
    private List<WidgetCard> cards = Collections.emptyList();
    private int current;
    private boolean sliding;
    /** Of the page, for which the strips are drawn. */
    private int edgeHeight;
    private float downX;
    private float downY;
    /** The present touch cannot become a swipe any more: it was one already, or there are two fingers. */
    private boolean decided = true;

    /**
     * @param seenChanged after this rests() has other answers
     * @param turned      gets the widget ID of a page that the user has chosen
     */
    BigPlace(Context c, Palette p, Runnable seenChanged, Consumer<String> turned) {
        super(c);
        palette = p;
        this.seenChanged = seenChanged;
        this.turned = turned;
        least = Ui.dp(c, Swipe.LEAST_DP);
        names = new LinearLayout(c);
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

    /** The two sunken fields, for the picture behind the screen. */
    Still still() {
        boolean names = cards.size() > 1;
        return (m, w, h) -> {
            float in = INSET * m.dp;
            float high = HomePlan.NAMES_HEIGHT * m.dp;
            if (names) m.well(in, in, w - 2 * in, high, NAMES_RADIUS * m.dp);
            float top = names ? in + high + BELOW_NAMES * m.dp : in;
            float radius = CARD_RADIUS * m.dp;
            m.rect(in, top, w - 2 * in, h - top - in, radius, Material.down(top, h - in, m.p.screen0, m.p.screen1));
            m.wellEdge(in, top, w - 2 * in, h - top - in, radius, Material.INNER);
        };
    }

    /** Takes over the pages. The present one stays when it is still there. */
    void cards(List<WidgetCard> now) {
        if (now.equals(cards)) return;
        String before = cards.isEmpty() ? "" : cards.get(current).spec.id;
        endSlide();
        for (WidgetCard c : cards) {
            if (!now.contains(c)) removeView(c);
        }
        cards = now;
        for (WidgetCard c : cards) {
            if (c.getParent() == null) addView(c, 1); // Below the strips.
        }
        current = find(before);
        drawNames();
        arrange();
    }

    /** Without a slide. The caller knows the page already, so turned is not called. */
    void page(String id) {
        int wanted = find(id);
        if (wanted == current && !sliding) return;
        endSlide();
        current = wanted;
        arrange();
        seenChanged.run();
    }

    void palette(Palette p) {
        palette = p;
        upper.palette(p);
        lower.palette(p);
        drawNames();
    }

    /** Whether this is the page that is seen, and it does not move. */
    boolean rests(WidgetCard c) {
        return !sliding && current < cards.size() && cards.get(current) == c;
    }

    private int find(String id) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).spec.id.equals(id)) return i;
        }
        return 0;
    }

    private void arrange() {
        for (int i = 0; i < cards.size(); i++) cards.get(i).setVisibility(i == current ? VISIBLE : INVISIBLE);
        markName();
        // Android looks for the hole of a surface only during a layout.
        requestLayout();
    }

    /** @param side 1 when the new page comes from the right, -1 from the left */
    private void turn(int to, int side) {
        if (to >= cards.size()) return;
        endSlide();
        if (to == current) {
            seenChanged.run();
            return;
        }
        current = to;
        sliding = true;
        turned.accept(cards.get(to).spec.id);
        seenChanged.run();
        arrange();
        WidgetCard next = cards.get(to);
        next.setTranslationX(side * getWidth());
        next.animate().translationX(0).setDuration(SLIDE_MS).setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    sliding = false;
                    seenChanged.run();
                });
    }

    private void endSlide() {
        for (WidgetCard c : cards) {
            // Without its end action.
            c.animate().cancel();
            c.setTranslationX(0);
        }
        sliding = false;
    }

    private void drawNames() {
        names.removeAllViews();
        names.setVisibility(cards.size() > 1 ? VISIBLE : GONE);
        if (cards.size() < 2) return;
        Context c = getContext();
        for (int i = 0; i < cards.size(); i++) {
            int page = i;
            WidgetSpec spec = cards.get(i).spec;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1);
            names.addView(new PageName(c, palette, spec.iconRes, spec.titleRes, i == 0, i == cards.size() - 1, () -> {
                if (page != current) turn(page, page > current ? 1 : -1);
            }), lp);
        }
        markName();
    }

    private void markName() {
        for (int i = 0; i < names.getChildCount(); i++) {
            boolean off = cards.get(i).spec.id.equals(WidgetSpec.RADAR) && !news.watching();
            ((PageName) names.getChildAt(i)).state(i == current, off);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        return follow(e);
    }

    @Override
    @SuppressLint("ClickableViewAccessibility") // The names do the same with a click.
    public boolean onTouchEvent(MotionEvent e) {
        follow(e);
        return cards.size() > 1;
    }

    /** @return true when this touch has just become a swipe, so that the card gets no tap */
    private boolean follow(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                decided = cards.size() < 2;
                return false;
            case MotionEvent.ACTION_POINTER_DOWN:
                decided = true;
                return false;
            case MotionEvent.ACTION_MOVE:
                int direction = decided ? 0 : Swipe.direction(e.getX() - downX, e.getY() - downY, least);
                if (direction == 0) return false;
                decided = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                // There are two pages, so a swipe to either side leads to the other one. Not in the middle of a touch event.
                post(() -> {
                    if (cards.size() > 1) turn((current + 1) % cards.size(), -direction);
                });
                return true;
            default:
                return false;
        }
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        int in = Ui.dp(getContext(), INSET);
        int wide = MeasureSpec.makeMeasureSpec(Math.max(0, w - 2 * in), MeasureSpec.EXACTLY);
        names.measure(wide, MeasureSpec.makeMeasureSpec(Ui.dp(getContext(), HomePlan.NAMES_HEIGHT), MeasureSpec.EXACTLY));
        int high = MeasureSpec.makeMeasureSpec(Math.max(0, h - above() - in), MeasureSpec.EXACTLY);
        for (WidgetCard c : cards) c.measure(wide, high);
        int strip = MeasureSpec.makeMeasureSpec(Ui.dp(getContext(), STRIP), MeasureSpec.EXACTLY);
        upper.measure(wide, strip);
        lower.measure(wide, strip);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int above = above();
        int in = Ui.dp(getContext(), INSET);
        names.layout(in, in, r - l - in, in + names.getMeasuredHeight());
        int right = r - l - in;
        int bottom = b - t - in;
        for (WidgetCard c : cards) c.layout(in, above, right, bottom);
        if (edgeHeight != bottom - above) {
            edgeHeight = bottom - above;
            upper.still(edge(edgeHeight, 0));
            lower.still(edge(edgeHeight, edgeHeight - lower.getMeasuredHeight()));
        }
        upper.layout(in, above, right, above + upper.getMeasuredHeight());
        lower.layout(in, bottom - lower.getMeasuredHeight(), right, bottom);
    }

    /** @param from the strip shows the field from here on, in pixels */
    private static Still edge(int height, int from) {
        return (m, w, h) -> {
            m.canvas.translate(0, -from);
            m.wellEdge(0, 0, w, height, CARD_RADIUS * m.dp, Material.INNER);
        };
    }

    private int above() {
        return Ui.dp(getContext(), cards.size() > 1 ? INSET + HomePlan.NAMES_HEIGHT + BELOW_NAMES : INSET);
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }
}
