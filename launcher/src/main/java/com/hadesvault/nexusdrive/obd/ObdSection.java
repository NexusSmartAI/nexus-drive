/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.provider.Settings;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Settings page: which adapter, and which values the widget shows. */
final class ObdSection implements SettingsSection {
    static final String ID = "obd";
    private static final int ASK_BLUETOOTH = 1;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int titleRes() {
        return R.string.obd_app_name;
    }

    @Override
    public int iconRes() {
        return R.drawable.obd_gauge;
    }

    @Override
    public int order() {
        return 400;
    }

    @Override
    public boolean everyday() {
        return false;
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.info(a.getString(R.string.obd_read_only_title), a.getString(R.string.obd_read_only_text)));
        rows.add(Row.choice(a.getString(R.string.obd_adapter), a.getString(R.string.obd_adapter_hint), ObdKeys.KIND,
                Arrays.asList(AdapterAddress.Kind.values()),
                Arrays.asList(a.getString(R.string.obd_adapter_auto), a.getString(R.string.obd_adapter_none), a.getString(R.string.obd_adapter_bluetooth),
                        a.getString(R.string.obd_adapter_wifi))).onChanged(host::refresh));
        switch (host.core().settings().get(ObdKeys.KIND)) {
            case BLUETOOTH:
                bluetooth(host, a, rows);
                break;
            case WIFI:
                rows.add(Row.text(a.getString(R.string.obd_wifi_address), a.getString(R.string.obd_wifi_hint),
                        ObdKeys.WIFI).onChanged(host::refresh));
                if (ObdKeys.address(host.core().settings()) == null) {
                    rows.add(Row.info(a.getString(R.string.obd_wifi_wrong_title),
                            a.getString(R.string.obd_wifi_wrong)));
                }
                break;
            default:
                break;
        }
        values(a, rows, ObdKeys.choices(host.core().settings()));
        return rows;
    }

    private static void bluetooth(RowHost host, Activity a, List<Row> rows) {
        if (!AdapterSocket.mayUseBluetooth(a)) {
            rows.add(Row.action(a.getString(R.string.obd_allow_bluetooth), a.getString(R.string.obd_phase_no_permission),
                    () -> host.requestPermissions(ASK_BLUETOOTH, Manifest.permission.BLUETOOTH_CONNECT)));
            return;
        }
        PairedDevices paired = PairedDevices.of(a);
        if (!paired.names.isEmpty()) {
            rows.add(Row.choice(a.getString(R.string.obd_paired), "", ObdKeys.BLUETOOTH, paired.addresses,
                    paired.names));
        }
        rows.add(Row.action(a.getString(R.string.obd_pair), a.getString(R.string.obd_pair_hint), () -> {
            if (!Launch.start(a, new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))) {
                host.message(a.getString(R.string.obd_no_bluetooth_settings));
            }
        }));
    }

    private static void values(Activity a, List<Row> rows, List<Metric> choices) {
        List<String> ids = new ArrayList<>();
        List<String> names = new ArrayList<>();
        ids.add("");
        names.add(a.getString(R.string.obd_nothing));
        for (Metric m : choices) {
            ids.add(m.id);
            names.add(a.getString(m.titleRes));
        }
        for (int i = 0; i < ObdKeys.SHOWN.size(); i++) {
            rows.add(Row.choice(a.getString(R.string.obd_value_place, i + 1),
                    i == 0 ? a.getString(R.string.obd_value_hint) : "", ObdKeys.SHOWN.get(i), ids, names));
        }
    }

    @Override
    public void onPermissions(RowHost host, int code, boolean allGranted) {
        host.refresh();
    }
}
