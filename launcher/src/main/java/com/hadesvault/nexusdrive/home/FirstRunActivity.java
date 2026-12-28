/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.ArrayList;
import java.util.List;

/** One short page at the first start. Everything on it is optional. The packages add the few rows they need. */
public final class FirstRunActivity extends NexusActivity {
    private static final int ASK_POSITION = 1;

    private final PermissionAsk permissions = new PermissionAsk();
    private EditText carName;
    private TextView position;
    private TextView home;
    /** Answers for a package have its place in the list and its own code: 100 * (place + 1) + code. */
    private static final int PER_SECTION = 100;
    private final List<SettingsSection> sections = new ArrayList<>();
    private LinearLayout setup;
    private boolean started;
    private Cancel apps = Cancel.NONE;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        PageView page = new PageView(this, palette(), getString(R.string.home_first_run_heading), false);
        page.text(getString(R.string.home_first_run_text));

        page.heading(getString(R.string.home_car_name));
        carName = new EditText(this);
        carName.setText(core().settings().get(CoreKeys.CAR_NAME));
        carName.setSingleLine();
        carName.setTextColor(palette().text);
        carName.setHint(R.string.home_car_name_hint);
        carName.setHintTextColor(palette().textDim);
        carName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        carName.setBackground(Ui.area(this, palette().raised));
        carName.setMinHeight(Ui.dp(this, Ui.TOUCH));
        carName.setContentDescription(getString(R.string.home_car_name));
        int pad = Ui.dp(this, 16);
        carName.setPadding(pad, 0, pad, 0);
        int widest = getResources().getDisplayMetrics().widthPixels - 3 * pad;
        page.view(carName, Ui.GAP, Math.min(Ui.dp(this, 420), widest));

        page.heading(getString(R.string.home_first_run_position));
        page.text(getString(R.string.home_first_run_position_text));
        position = page.button(getString(R.string.home_first_run_position_button), false, () -> permissions.ask(this,
                ASK_POSITION, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION));

        page.heading(getString(R.string.home_first_run_home));
        page.text(getString(R.string.home_first_run_home_text));
        home = page.button(getString(R.string.home_first_run_home_button), false, () -> HomeApps.openHomeChoice(this));

        setup = new LinearLayout(this);
        setup.setOrientation(LinearLayout.VERTICAL);
        page.view(setup, 0, LinearLayout.LayoutParams.MATCH_PARENT);
        sections.addAll(core().registry().sections());

        page.text(getString(R.string.home_first_run_later));
        page.button(getString(R.string.home_first_run_done), true, this::finish);
        setContent(page);
        // Otherwise the keyboard opens at once and covers half of the page.
        page.setFocusableInTouchMode(true);
        page.requestFocus();
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        AppRepo repo = AppRepo.get(core());
        apps = repo.listen(this::drawSetup);
        repo.start();
    }

    @Override
    protected void onStop() {
        started = false;
        apps.cancel();
        super.onStop();
    }

    private void drawSetup() {
        if (!started) return;
        setup.removeAllViews();
        RowViews views = new RowViews(this, core(), palette(), this::drawSetup, this::fault);
        for (int i = 0; i < sections.size(); i++) {
            SettingsSection s = sections.get(i);
            RowHost host = new Host(i);
            guard(() -> {
                List<Row> rows = s.firstRun(host);
                if (rows.isEmpty()) return;
                TextView heading = Ui.text(this, palette().text, 22);
                heading.setText(s.titleRes());
                heading.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 6));
                setup.addView(heading);
                for (Row r : rows) setup.addView(views.view(r));
            });
        }
    }

    /** A fault in one package must not close this page. */
    private void guard(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            fault(e);
        }
    }

    private void fault(RuntimeException e) {
        core().report("first_run", e);
    }

    @Override
    protected void onResume() {
        super.onResume();
        drawSetup();
        boolean granted = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        done(position, granted, R.string.home_first_run_position_ok);
        done(home, HomeApps.isDefault(this), R.string.home_first_run_home_ok);
    }

    @Override
    protected void onPause() {
        // Here and not in onStop(): that would come after the settings have opened the same section.
        for (SettingsSection s : sections) guard(s::onLeave);
        String name = carName.getText().toString().trim();
        if (!name.isEmpty()) core().settings().set(CoreKeys.CAR_NAME, name);
        super.onPause();
    }

    /** Leaving in any way counts as done: this page never comes twice. */
    @Override
    public void finish() {
        core().settings().set(HomeKeys.FIRST_RUN_DONE, true);
        super.finish();
    }

    @Override
    protected void onDestroy() {
        // The home key ends this page without calling finish().
        if (isFinishing()) core().settings().set(HomeKeys.FIRST_RUN_DONE, true);
        Sheet.closeAll(this);
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] wanted, int[] results) {
        super.onRequestPermissionsResult(code, wanted, results);
        boolean granted = permissions.answered(this, palette(), wanted, results);
        core().position().permissionChanged();
        int at = code / PER_SECTION - 1;
        if (at >= 0 && at < sections.size()) {
            guard(() -> sections.get(at).onPermissions(new Host(at), code % PER_SECTION, granted));
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        int at = code / PER_SECTION - 1;
        if (at >= 0 && at < sections.size()) {
            guard(() -> sections.get(at).onResult(new Host(at), code % PER_SECTION, result, data));
        }
    }

    private static void done(TextView button, boolean done, int text) {
        if (!done) return;
        button.setText(text);
        button.setEnabled(false);
    }

    /** What a package sees of this page. */
    private final class Host implements RowHost {
        private final int code;

        Host(int section) {
            code = PER_SECTION * (section + 1);
        }

        @Override
        public Activity activity() {
            return FirstRunActivity.this;
        }

        @Override
        public Core core() {
            return FirstRunActivity.this.core();
        }

        @Override
        public void refresh() {
            drawSetup();
        }

        @Override
        public void startForResult(Intent intent, int own) {
            if (!Launch.forResult(FirstRunActivity.this, intent, code + own)) {
                message(getString(R.string.home_not_available));
            }
        }

        @Override
        public void requestPermissions(int own, String... wanted) {
            permissions.ask(FirstRunActivity.this, code + own, wanted);
        }

        @Override
        public void message(CharSequence text) {
            Toast.makeText(FirstRunActivity.this, text, Toast.LENGTH_LONG).show();
        }

        @Override
        public void confirm(CharSequence title, CharSequence text, CharSequence yesLabel, Runnable yes) {
            new Sheet(FirstRunActivity.this, palette(), title).text(text)
                    .button(getString(R.string.home_cancel), false, true, () -> { })
                    .button(yesLabel, true, true, yes)
                    .show();
        }
    }
}
