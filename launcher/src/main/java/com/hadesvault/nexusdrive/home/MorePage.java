/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.core.PageHead;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.List;
import java.util.function.Consumer;

/**
 * Everything that is seldom changed: the groups at the left on one tile, and the open group beside it. A narrow screen shows
 * one of the two at a time.
 */
@SuppressLint("ViewConstructor")
final class MorePage extends ViewGroup {
    /** From this width on both are in sight, in dp. */
    static final int WIDE = 720;
    private static final int LIST = 300;
    private static final int LINE = 72;
    /** From one line to the next, where there is room. */
    private static final int PITCH = 79;

    private final Palette palette;
    private final PageHead head;
    private final StillView ground;
    /** Null when it is not in sight. */
    private ScrollView list;
    private LinearLayout lines;
    private View chosenLine;
    private ScrollView page;
    private final int[] corner = new int[2];
    /** Where the tile of the list was drawn last, so that a layout for another reason draws nothing. */
    private String baked = "";

    MorePage(Context c, Palette p, PageHead head, StillView ground) {
        super(c);
        palette = p;
        this.head = head;
        this.ground = ground;
        addView(head);
    }

    /** @param chosen the open group, or null. @param open gets the ID of a group */
    void list(List<SettingsGroups.Group> groups, String chosen, Consumer<String> open) {
        lines = new LinearLayout(getContext());
        lines.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(getContext(), 8);
        lines.setPadding(pad, pad, pad, pad);
        for (SettingsGroups.Group g : groups) {
            View line = line(g, g.id.equals(chosen), () -> open.accept(g.id));
            if (g.id.equals(chosen)) chosenLine = line;
            lines.addView(line, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, Ui.dp(getContext(), LINE)));
        }
        list = scroll(lines);
        addView(list);
    }

    private View line(SettingsGroups.Group g, boolean chosen, Runnable tap) {
        Context c = getContext();
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(c, 16);
        row.setPadding(pad, 0, pad / 2, 0);
        row.setBackground(chosen ? Ui.key(c, palette, palette.key0, palette.key1, Ui.KEY_RADIUS)
                : Ui.touchArea(c, 0, palette.text, Ui.KEY_RADIUS));
        row.setSelected(chosen);
        row.setFocusable(true);
        row.setOnClickListener(v -> tap.run());
        row.addView(Ui.sign(c, g.iconRes, chosen ? palette.accentText : palette.textDim, 28, null));
        TextView t = Ui.text(c, chosen ? palette.text : palette.textDim, 20);
        if (chosen) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setText(g.titleRes);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(pad, 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        return row;
    }

    /** @param tiles one below the other */
    void page(List<View> tiles) {
        LinearLayout column = new LinearLayout(getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        int gap = Ui.dp(getContext(), Ui.GAP);
        for (View v : tiles) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            column.addView(v, lp);
        }
        page = scroll(column);
        // The tiles pass below the head, but begin at the same height as the list.
        page.setPadding(0, Ui.dp(getContext(), FirstPlan.TOP - PageHead.HEIGHT), 0, 0);
        page.setClipToPadding(false);
        addView(page);
    }

    private ScrollView scroll(View content) {
        ScrollView s = new ScrollView(getContext());
        s.setVerticalScrollBarEnabled(false);
        s.addView(content);
        return s;
    }

    int place() {
        return page == null ? 0 : page.getScrollY();
    }

    int listPlace() {
        return list == null ? 0 : list.getScrollY();
    }

    /** @param tile when it is not negative, the page begins with this tile and not at pageY */
    void place(int pageY, int tile, int listY) {
        if (page != null && (pageY > 0 || tile > 0)) {
            ScrollView p = page;
            p.post(() -> p.scrollTo(0, tile > 0 ? ((ViewGroup) p.getChildAt(0)).getChildAt(tile).getTop() : pageY));
        }
        if (list != null) {
            ScrollView l = list;
            View line = chosenLine;
            l.post(() -> l.scrollTo(0, line == null ? listY : SettingsActivity.see(listY, line.getTop(), line.getBottom(), l.getHeight())));
        }
    }

    private boolean both() {
        return list != null && page != null;
    }

    private int listWidth(int w) {
        int gap = Ui.dp(getContext(), Ui.GAP);
        return both() ? Math.min(Ui.dp(getContext(), LIST), w * 29 / 100) : w - 2 * gap;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        int gap = Ui.dp(getContext(), Ui.GAP);
        head.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        if (list != null) {
            int high = h - Ui.dp(getContext(), FirstPlan.TOP) - gap;
            // All groups at once when that is possible without making a line too low for a finger.
            int pitch = Math.max(Ui.dp(getContext(), Ui.TOUCH), Math.min(Ui.dp(getContext(), PITCH),
                    (high - 2 * lines.getPaddingTop()) / Math.max(1, lines.getChildCount())));
            int line = Math.min(pitch, Ui.dp(getContext(), LINE));
            for (int i = 0; i < lines.getChildCount(); i++) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) lines.getChildAt(i).getLayoutParams();
                lp.height = line;
                lp.bottomMargin = pitch - line;
            }
            list.measure(MeasureSpec.makeMeasureSpec(listWidth(w), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(high, MeasureSpec.EXACTLY));
        }
        if (page != null) {
            int left = both() ? listWidth(w) + 2 * gap : gap;
            page.measure(MeasureSpec.makeMeasureSpec(w - left - gap, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h - head.getMeasuredHeight(), MeasureSpec.EXACTLY));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int gap = Ui.dp(getContext(), Ui.GAP);
        head.layout(0, 0, r - l, head.getMeasuredHeight());
        if (list != null) {
            int top = Ui.dp(getContext(), FirstPlan.TOP);
            list.layout(gap, top, gap + list.getMeasuredWidth(), top + list.getMeasuredHeight());
        }
        if (page != null) page.layout(r - l - gap - page.getMeasuredWidth(), head.getMeasuredHeight(), r - l - gap, b - t);
        bake();
    }

    private void bake() {
        getLocationInWindow(corner);
        float x = corner[0] + (list == null ? 0 : list.getLeft());
        float y = corner[1] + (list == null ? 0 : list.getTop());
        float w = list == null ? 0 : list.getWidth();
        float h = list == null ? 0 : list.getHeight();
        String now = x + " " + y + " " + w + " " + h;
        if (now.equals(baked)) return;
        baked = now;
        ground.still((m, screenW, screenH) -> {
            if (w > 0) m.tile(x, y, w, h, Ui.RADIUS * m.dp);
        });
    }

    /** What the picture behind shows already, taken over from the page that this one replaces. */
    void goOn(MorePage before) {
        baked = before.baked;
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }
}
