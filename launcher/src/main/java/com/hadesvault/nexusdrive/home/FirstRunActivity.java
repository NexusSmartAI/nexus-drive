package com.hadesvault.nexusdrive.home;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Ui;

/** One short page at the first start. Everything on it is optional. */
public final class FirstRunActivity extends NexusActivity {
    private static final int ASK_POSITION = 1;

    private final PermissionAsk permissions = new PermissionAsk();
    private EditText carName;
    private TextView position;
    private TextView home;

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

        page.text(getString(R.string.home_first_run_later));
        page.button(getString(R.string.home_first_run_done), true, this::finish);
        setContent(page);
        // Otherwise the keyboard opens at once and covers half of the page.
        page.setFocusableInTouchMode(true);
        page.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean granted = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        done(position, granted, R.string.home_first_run_position_ok);
        done(home, HomeApps.isDefault(this), R.string.home_first_run_home_ok);
    }

    @Override
    protected void onPause() {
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
        permissions.answered(this, palette(), wanted, results);
        core().position().permissionChanged();
    }

    private static void done(TextView button, boolean done, int text) {
        if (!done) return;
        button.setText(text);
        button.setEnabled(false);
    }
}
