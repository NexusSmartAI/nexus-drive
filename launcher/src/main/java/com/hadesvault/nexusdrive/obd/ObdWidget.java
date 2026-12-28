/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.core.Widget;
import com.hadesvault.nexusdrive.core.WidgetHost;
import com.hadesvault.nexusdrive.core.WidgetState;

/** A few live values from the car. When there is no connection it says why instead. */
final class ObdWidget implements Widget {
    /** Below this height the title gives its place to the sentence. */
    private static final int LOW_CARD_DP = 116;

    private WidgetHost host;
    private Palette palette;
    private FrameLayout root;
    private ValuesView values;
    private Cancel watching = Cancel.NONE;
    /** The phase that the view shows now, or null. */
    private Phase drawn;
    private boolean visible;

    @Override
    public View create(WidgetHost host) {
        this.host = host;
        palette = host.palette();
        root = new FrameLayout(host.context());
        return root;
    }

    @Override
    public void show() {
        visible = true;
        watching.cancel();
        // Draw again in any case: a permission may have changed.
        drawn = null;
        watching = ObdLink.get(host.core()).watch(PollScheduler.Rate.WIDGET, host.guard(this::refresh));
        refresh();
    }

    @Override
    public void hide() {
        visible = false;
        watching.cancel();
        watching = Cancel.NONE;
    }

    @Override
    public void trim(int level) {
        // Keeps nothing worth freeing.
    }

    @Override
    public void destroy() {
        if (root != null) root.removeAllViews();
        values = null;
        host = null;
    }

    @Override
    public void theme(Palette palette) {
        this.palette = palette;
        drawn = null;
        if (visible) refresh();
    }

    @Override
    public WidgetState state() {
        Phase p = drawn == null ? Phase.OFF : drawn;
        if (p == Phase.CONNECTED) return WidgetState.ok();
        return WidgetState.of(p.needsUser() ? WidgetState.Status.NEEDS_SETUP : WidgetState.Status.WAITING, p.code());
    }

    private void refresh() {
        if (!visible) return;
        LinkBoard board = ObdLink.get(host.core()).board();
        Phase phase = board.phase();
        if (phase != drawn) {
            build(phase);
            drawn = phase;
        }
        if (phase == Phase.CONNECTED) {
            values.metrics(ObdKeys.shown(host.core().settings()));
            values.update(board, Core.elapsed(), Units.of(host.core().settings()));
        }
    }

    private void build(Phase phase) {
        Context c = host.context();
        root.removeAllViews();
        View content;
        if (phase == Phase.CONNECTED) {
            values = new ValuesView(c, palette);
            content = values;
            content.setOnClickListener(v -> open());
            content.setContentDescription(c.getString(R.string.obd_widget_spoken, c.getString(phase.textRes)));
        } else if (phase == Phase.NO_PERMISSION) {
            content = Ui.message(c, palette, c.getString(phase.textRes), c.getString(R.string.obd_allow),
                    () -> host.requestPermissions(Manifest.permission.BLUETOOTH_CONNECT));
        } else if (phase.needsUser()) {
            content = Ui.message(c, palette, c.getString(phase.textRes), c.getString(R.string.obd_set_up),
                    () -> host.openSettings(ObdSection.ID));
        } else {
            content = waiting(c, phase);
            content.setOnClickListener(v -> open());
        }
        root.addView(content, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private View waiting(Context c, Phase phase) {
        TextView title = Ui.text(c, palette.text, 22);
        int low = Ui.dp(c, LOW_CARD_DP);
        LinearLayout box = new LinearLayout(c) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                int wanted = MeasureSpec.getSize(heightSpec) < low ? GONE : VISIBLE;
                if (title.getVisibility() != wanted) title.setVisibility(wanted);
                super.onMeasure(widthSpec, heightSpec);
            }
        };
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        int pad = Ui.dp(c, Ui.GAP);
        box.setPadding(pad, pad, pad, pad);
        title.setText(R.string.obd_app_name);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        TextView text = Ui.text(c, palette.textDim, Ui.TEXT_MIN);
        text.setText(phase.textRes);
        text.setGravity(Gravity.CENTER);
        box.addView(text);
        return box;
    }

    private void open() {
        host.start(new Intent(host.context(), ObdActivity.class));
    }
}
