/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.core.Widget;
import com.hadesvault.nexusdrive.core.WidgetHost;
import com.hadesvault.nexusdrive.core.WidgetState;

/**
 * A few live values from the car. While no car answers it shows the trip instead, and only when the user has to do something
 * for an adapter that he has named does it say so.
 */
final class ObdWidget implements Widget {
    private WidgetHost host;
    private Palette palette;
    private FrameLayout root;
    private ValuesView values;
    /** The values without an adapter, or null. */
    private TripView trip;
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
        if (trip != null) trip.end();
    }

    @Override
    public void trim(int level) {
        // Keeps nothing worth freeing.
    }

    @Override
    public void destroy() {
        if (root != null) root.removeAllViews();
        values = null;
        trip = null;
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
        if (p == Phase.CONNECTED || trip != null) return WidgetState.of(WidgetState.Status.OK, p.code());
        return WidgetState.of(p.needsUser() ? WidgetState.Status.NEEDS_SETUP : WidgetState.Status.WAITING, p.code());
    }

    private void refresh() {
        if (!visible) return;
        LinkBoard board = ObdLink.get(host.core()).board();
        Phase phase = board.phase();
        // Nobody has asked for an adapter, so nothing here asks for one. The sign in the top bar tells that it is looked for.
        boolean quiet = phase != Phase.CONNECTED && !(phase.needsUser() && ObdKeys.named(host.core().settings()));
        if (quiet && trip != null && drawn != null) {
            drawn = phase;
        } else if (phase != drawn) {
            build(phase, quiet);
            drawn = phase;
        }
        if (phase == Phase.CONNECTED) {
            values.metrics(ObdKeys.shown(host.core().settings()));
            values.update(board, Core.elapsed(), Units.of(host.core().settings()));
        }
    }

    private void build(Phase phase, boolean quiet) {
        Context c = host.context();
        if (trip != null) trip.end();
        trip = null;
        root.removeAllViews();
        View content;
        if (quiet) {
            trip = new TripView(c, host, palette);
            trip.setOnClickListener(v -> open());
            trip.begin();
            host.still(TripStill.ALWAYS);
            content = trip;
        } else if (phase == Phase.CONNECTED) {
            values = new ValuesView(c, palette, host::still);
            content = values;
            content.setOnClickListener(v -> open());
            content.setContentDescription(c.getString(R.string.obd_widget_spoken, c.getString(phase.textRes)));
        } else {
            host.still(null);
            boolean allow = phase == Phase.NO_PERMISSION;
            content = Ui.message(c, palette, c.getString(phase.textRes), c.getString(allow ? R.string.obd_allow : R.string.obd_set_up),
                    allow ? () -> host.requestPermissions(Manifest.permission.BLUETOOTH_CONNECT)
                            : () -> host.openSettings(ObdSection.ID));
        }
        root.addView(content, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void open() {
        host.start(new Intent(host.context(), ObdActivity.class));
    }
}
