/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.PageHead;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.PermissionQuestion;
import com.hadesvault.nexusdrive.core.Ui;

/**
 * The OBD app screen: live values, fault codes, car details and the choice of the adapter.
 * It is exported, so nothing from the intent that started it is ever read.
 */
public final class ObdActivity extends NexusActivity {
    private enum Page {
        LIVE(R.string.obd_page_live), FAULTS(R.string.obd_page_faults), CAR(R.string.obd_page_car),
        ADAPTER(R.string.obd_adapter);

        final int titleRes;

        Page(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    private static final String KEEP_PAGE = "page";
    private static final String KEEP_ADDRESS = "address";

    private final PermissionQuestion question = new PermissionQuestion();
    private final AdapterPanel.Draft draft = new AdapterPanel.Draft();
    private Page page = Page.LIVE;
    private Panel panel;
    private TextView phaseText;
    private TextView again;
    private boolean started;
    private Cancel watching = Cancel.NONE;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // Android would keep a picture of this window for the list of recent apps, with the vehicle number on it.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if (saved != null) draft.address = saved.getString(KEEP_ADDRESS);
        int kept = saved == null ? -1 : saved.getInt(KEEP_PAGE, -1);
        if (kept >= 0 && kept < Page.values().length) page = Page.values()[kept];
        else if (ObdKeys.address(core().settings()) == null) page = Page.ADAPTER;
        build();
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        watching = link().watch(PollScheduler.Rate.DASHBOARD, this::refresh);
        panel.show();
        refresh();
    }

    @Override
    protected void onStop() {
        started = false;
        panel.hide();
        link().focus(null);
        watching.cancel();
        watching = Cancel.NONE;
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(KEEP_PAGE, page.ordinal());
        out.putString(KEEP_ADDRESS, draft.address);
    }

    @Override
    public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        rebuild();
    }

    @Override
    protected void onPalette(Palette palette) {
        rebuild();
    }

    private void rebuild() {
        if (started) panel.hide();
        build();
        if (started) {
            panel.show();
            refresh();
        }
    }

    private ObdLink link() {
        return ObdLink.get(core());
    }

    private void build() {
        Palette p = palette();
        int gap = Ui.dp(this, Ui.GAP);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        root.addView(new PageHead(this, p, getString(R.string.obd_app_name), getString(R.string.home_back), this::finish));

        LinearLayout tabs = new LinearLayout(this);
        int in = Ui.dp(this, 4);
        tabs.setPadding(in, in, in, in);
        tabs.setBackground(Ui.well(this, p, Ui.KEY_RADIUS));
        for (Page choice : Page.values()) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            if (tabs.getChildCount() > 0) lp.leftMargin = in;
            tabs.addView(Ui.answer(this, p, null, getString(choice.titleRes), choice == page, () -> open(choice)), lp);
        }
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-1, -2);
        place.setMargins(gap, Ui.dp(this, 8), gap, 0);
        root.addView(tabs, place);

        LinearLayout state = new LinearLayout(this);
        state.setGravity(Gravity.CENTER_VERTICAL);
        state.setMinimumHeight(Ui.dp(this, 48));
        state.setPadding(Ui.dp(this, 34), 0, gap, 0);
        phaseText = Ui.text(this, p.textDim, Ui.TEXT_MIN);
        state.addView(phaseText, new LinearLayout.LayoutParams(0, -2, 1));
        again = Ui.button(this, p, getString(R.string.obd_try_now), false, () -> link().retryNow());
        LinearLayout.LayoutParams free = new LinearLayout.LayoutParams(-2, -2);
        free.setMargins(gap, gap, 0, gap);
        state.addView(again, free);
        root.addView(state, new LinearLayout.LayoutParams(-1, -2));

        panel = panel();
        root.addView(panel.view(), new LinearLayout.LayoutParams(-1, 0, 1));
        FrameLayout outer = new FrameLayout(this);
        outer.addView(root);
        setContent(outer);
        showPhase();
    }

    private Panel panel() {
        switch (page) {
            case FAULTS: return new FaultPanel(this, core(), palette());
            case CAR: return new CarPanel(this, core(), palette());
            case ADAPTER: return new AdapterPanel(this, core(), palette(), question, draft);
            default: return new LivePanel(this, core(), palette());
        }
    }

    private void open(Page next) {
        if (next == page) return;
        if (started) panel.hide();
        page = next;
        build();
        if (started) {
            panel.show();
            refresh();
        }
    }

    private void refresh() {
        if (!started) return;
        showPhase();
        panel.refresh();
    }

    private void showPhase() {
        Phase phase = link().board().phase();
        CharSequence text = getText(phase.textRes);
        if (!text.toString().contentEquals(phaseText.getText())) phaseText.setText(text);
        // Brighter when it stands still. No colour: a missing connection is no fault of the car.
        phaseText.setTextColor(phase == Phase.CONNECTED || phase.needsUser() ? palette().text : palette().textDim);
        boolean pausing = phase == Phase.RETRY || phase == Phase.WAITING_CAR || phase.needsUser()
                && phase != Phase.NO_ADAPTER;
        again.setVisibility(pausing ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (question.blocked(this, permissions, results) && Launch.ownAppInfo(this)) {
            Toast.makeText(this, R.string.core_permission_blocked, Toast.LENGTH_LONG).show();
        }
        // The same after yes and no: the page looks at the permission itself.
        link().retryNow();
        rebuild();
    }
}
