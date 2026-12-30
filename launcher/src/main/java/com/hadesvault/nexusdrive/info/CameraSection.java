/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.FreeWindow;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.radar.core.source.CameraConsent;
import com.hadesvault.radar.core.source.CameraGuard;
import com.hadesvault.radar.core.source.CameraRule;
import com.hadesvault.nexusdrive.info.InfoKeys.CameraMode;
import com.hadesvault.nexusdrive.info.InfoKeys.WindowTrial;

import java.util.ArrayList;
import java.util.List;

/** Settings of the camera card. */
final class CameraSection implements SettingsSection {
    private static final int ASK_CAMERA = 1;

    /** Null until they have been read. Read again each time the page is opened: a USB camera may come and go. */
    private List<CameraList.Entry> cameras;
    private Cancel loading = Cancel.NONE;

    @Override
    public String id() {
        return InfoModule.CAMERA_SECTION;
    }

    @Override
    public int titleRes() {
        return R.string.info_camera_title;
    }

    @Override
    public int iconRes() {
        return R.drawable.info_camera;
    }

    @Override
    public int order() {
        return 200;
    }

    @Override
    public boolean everyday() {
        return false;
    }

    @Override
    public List<Row> rows(RowHost host) {
        Context c = host.activity();
        List<Row> rows = ways(host);
        if (View360.installed(c)) {
            rows.add(Row.toggle(c.getString(R.string.info_camera_place_row), c.getString(R.string.info_camera_place_note),
                    InfoKeys.CAMERA_PLACE_HINT));
        }
        if (View360.present(c) || host.core().settings().get(InfoKeys.CAMERA_MODE) != CameraMode.WINDOW
                || !FreeWindow.supported(c)) return rows;
        if (host.core().settings().get(InfoKeys.CAMERA_WINDOW) == WindowTrial.FULL_SCREEN) {
            rows.add(Row.action(c.getString(R.string.info_camera_covers), c.getString(R.string.info_camera_covers_note),
                    () -> {
                        forgetTrial(host);
                        host.refresh();
                    }));
        } else {
            rows.add(Row.toggle(c.getString(R.string.info_camera_auto), c.getString(R.string.info_camera_auto_note),
                    InfoKeys.CAMERA_AUTO));
        }
        return rows;
    }

    /** With another app or another way the window gets a new chance. */
    private static void forgetTrial(RowHost host) {
        host.core().settings().set(InfoKeys.CAMERA_WINDOW, WindowTrial.UNKNOWN);
    }

    /** Which app, and how to show it. */
    private List<Row> ways(RowHost host) {
        Context c = host.activity();
        boolean maker = View360.present(c);
        CameraMode mode = CameraRules.mode(host.core().settings().get(InfoKeys.CAMERA_MODE), maker);
        boolean windows = FreeWindow.supported(c);
        List<Row> rows = new ArrayList<>();
        rows.add(Row.app(c.getString(R.string.info_camera_app), c.getString(R.string.info_camera_app_note),
                InfoKeys.CAMERA_APP, CameraRules::score).onChanged(() -> forgetTrial(host)));

        List<CameraMode> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        values.add(CameraMode.SHORTCUT);
        labels.add(c.getString(R.string.info_camera_mode_shortcut));
        if (!maker && (windows || mode == CameraMode.WINDOW)) {
            values.add(CameraMode.WINDOW);
            labels.add(c.getString(R.string.info_camera_mode_window));
        }
        CameraRule rule = CameraGuard.rule(c);
        if (rule.open() || rule == CameraRule.ASK_OWNER || mode == CameraMode.DIRECT) {
            values.add(CameraMode.DIRECT);
            labels.add(c.getString(R.string.info_camera_mode_direct));
        }
        if (!maker) {
            rows.add(Row.choice(c.getString(R.string.info_camera_mode), c.getString(R.string.info_camera_mode_note),
                    InfoKeys.CAMERA_MODE, values, labels).onChanged(() -> modeChanged(host)));
        }
        if (!windows && !maker) {
            rows.add(Row.info(c.getString(R.string.info_camera_no_windows),
                    c.getString(R.string.info_camera_no_windows_note)));
        }
        if (maker) {
            rows.add(Row.info(c.getString(R.string.info_camera_maker), c.getString(R.string.info_camera_maker_note)));
        }
        if (mode != CameraMode.DIRECT) return rows;
        if (rule.open()) directRows(host, rows);
        else closedRows(host, rows, rule);
        return rows;
    }

    /** NexusDrive opens no camera here. Only on an unknown player the owner can change that, after a plain warning. */
    private void closedRows(RowHost host, List<Row> rows, CameraRule rule) {
        Context c = host.activity();
        if (rule != CameraRule.ASK_OWNER) {
            rows.add(Row.info(c.getString(R.string.info_camera_maker), c.getString(R.string.info_camera_closed_note)));
            return;
        }
        rows.add(Row.info(c.getString(R.string.info_camera_unknown), c.getString(R.string.info_camera_unknown_note)));
        rows.add(Row.action(c.getString(R.string.info_camera_unknown_yes), c.getString(R.string.info_camera_unknown_back),
                () -> {
                    if (!CameraConsent.give(c)) host.message(c.getString(R.string.info_camera_closed));
                    askCamera(host);
                    host.refresh();
                }));
    }

    /** Only when it is needed: a camera may be opened, and Android has not allowed it yet. */
    private void askCamera(RowHost host) {
        Context c = host.activity();
        if (!CameraGuard.forbidden(c) && !allowed(c)) host.requestPermissions(ASK_CAMERA, Manifest.permission.CAMERA);
    }

    private void directRows(RowHost host, List<Row> rows) {
        Context c = host.activity();
        rows.add(Row.info(c.getString(R.string.info_camera_warning), c.getString(R.string.info_camera_warning_note)));
        if (!allowed(c)) {
            rows.add(Row.action(c.getString(R.string.info_camera_allow), c.getString(R.string.info_camera_permission),
                    () -> host.requestPermissions(ASK_CAMERA, Manifest.permission.CAMERA)));
        }
        if (cameras == null) {
            rows.add(Row.info(c.getString(R.string.info_camera_id), c.getString(R.string.info_camera_looking)));
            loading.cancel();
            Context app = host.core().app();
            loading = host.core().exec().load(() -> CameraList.read(app), found -> {
                cameras = found;
                host.refresh();
            }, e -> {
                cameras = new ArrayList<>();
                host.refresh();
            });
            return;
        }
        if (cameras.isEmpty()) {
            rows.add(Row.info(c.getString(R.string.info_camera_id), c.getString(R.string.info_camera_none)));
            return;
        }
        List<String> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        values.add("");
        labels.add(c.getString(R.string.info_camera_id_none));
        for (CameraList.Entry e : cameras) {
            values.add(e.id);
            labels.add(c.getString(name(e.facing), e.id));
        }
        rows.add(Row.choice(c.getString(R.string.info_camera_id), c.getString(R.string.info_camera_id_note),
                InfoKeys.CAMERA_ID, values, labels));
    }

    private static int name(int facing) {
        switch (facing) {
            case CameraCharacteristics.LENS_FACING_FRONT:
                return R.string.info_camera_front;
            case CameraCharacteristics.LENS_FACING_BACK:
                return R.string.info_camera_back;
            case CameraCharacteristics.LENS_FACING_EXTERNAL:
                return R.string.info_camera_external;
            default:
                return R.string.info_camera_other;
        }
    }

    private void modeChanged(RowHost host) {
        forgetTrial(host);
        if (host.core().settings().get(InfoKeys.CAMERA_MODE) == CameraMode.DIRECT) askCamera(host);
        host.refresh();
    }

    private static boolean allowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onPermissions(RowHost host, int code, boolean allGranted) {
        if (code != ASK_CAMERA) return;
        if (!allGranted) host.message(host.activity().getString(R.string.info_camera_refused));
        host.refresh();
    }

    @Override
    public void onLeave() {
        loading.cancel();
        cameras = null;
    }
}
