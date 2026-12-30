/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.PermissionQuestion;
import com.hadesvault.nexusdrive.core.Ui;

/** Choice of the adapter, also reachable when the screen was opened without the home screen. */
final class AdapterPanel extends ListPanel {
    private static final int ASK_BLUETOOTH = 1;

    /** What the user has typed and not used yet. The screen keeps it when it builds its pages again. */
    static final class Draft {
        /** Null when nothing was typed. */
        String address;
    }

    private final PermissionQuestion question;
    private final Draft draft;
    private String wrong;

    AdapterPanel(Activity activity, Core core, Palette palette, PermissionQuestion question, Draft draft) {
        super(activity, core, palette);
        this.question = question;
        this.draft = draft;
    }

    @Override
    public void show() {
        // Drawn on each return, because the user may have paired a device in between.
        draw();
    }

    @Override
    public void refresh() {
        // Nothing here depends on the link, and drawing again would disturb typing.
    }

    @Override
    public void hide() {
        list.removeAllViews();
    }

    private void draw() {
        list.removeAllViews();
        line(string(R.string.obd_read_only_text));
        AdapterAddress.Kind kind = core.settings().get(ObdKeys.KIND);

        heading(string(R.string.obd_adapter_bluetooth));
        if (!AdapterSocket.mayUseBluetooth(activity)) {
            line(string(R.string.obd_phase_no_permission));
            button(string(R.string.obd_allow_bluetooth), true, () -> question.ask(activity, ASK_BLUETOOTH,
                    Manifest.permission.BLUETOOTH_CONNECT));
        } else {
            PairedDevices paired = PairedDevices.of(activity);
            line(string(paired.names.isEmpty() ? R.string.obd_none_paired : R.string.obd_choose_paired));
            String now = core.settings().get(ObdKeys.BLUETOOTH);
            for (int i = 0; i < paired.names.size(); i++) {
                String address = paired.addresses.get(i);
                button(paired.names.get(i), kind == AdapterAddress.Kind.BLUETOOTH && address.equals(now), () -> {
                    core.settings().set(ObdKeys.BLUETOOTH, address);
                    choose(AdapterAddress.Kind.BLUETOOTH);
                });
            }
            button(string(R.string.obd_pair), false, () -> {
                if (!Launch.start(activity, new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))) {
                    wrong = string(R.string.obd_no_bluetooth_settings);
                    draw();
                }
            });
        }

        heading(string(R.string.obd_adapter_wifi));
        line(string(R.string.obd_wifi_hint));
        EditText field = field();
        add(field, Ui.GAP);
        if (wrong != null) line(wrong);
        button(string(R.string.obd_wifi_use), kind == AdapterAddress.Kind.WIFI, () -> {
            String typed = field.getText().toString().trim();
            if (AdapterAddress.wifi(typed) == null) {
                wrong = string(R.string.obd_wifi_wrong);
                draw();
            } else {
                core.settings().set(ObdKeys.WIFI, typed);
                choose(AdapterAddress.Kind.WIFI);
            }
        });

        if (kind != AdapterAddress.Kind.AUTO) {
            heading(string(R.string.obd_adapter_auto));
            button(string(R.string.obd_adapter_auto_use), false, () -> choose(AdapterAddress.Kind.AUTO));
        }
        if (kind != AdapterAddress.Kind.NONE) {
            heading(string(R.string.obd_disconnect_title));
            button(string(R.string.obd_disconnect), false, () -> choose(AdapterAddress.Kind.NONE));
        }

        heading(string(R.string.obd_widget_values));
        button(string(R.string.obd_widget_values_choose), false, () -> Launch.settings(activity, ObdSection.ID));
    }

    private EditText field() {
        EditText f = new EditText(activity);
        f.setSingleLine(true);
        f.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        f.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        f.setFilters(new InputFilter[]{new InputFilter.LengthFilter(21)});
        f.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        f.setTextColor(palette.text);
        f.setMinHeight(Ui.dp(activity, Ui.TOUCH));
        int pad = Ui.dp(activity, Ui.GAP);
        f.setPadding(pad, 0, pad, 0);
        f.setBackground(Ui.area(activity, palette.raised));
        f.setContentDescription(string(R.string.obd_wifi_address));
        f.setText(draft.address != null ? draft.address : core.settings().get(ObdKeys.WIFI));
        f.setSelection(f.length());
        f.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                draft.address = text.toString();
            }
        });
        return f;
    }

    private void choose(AdapterAddress.Kind kind) {
        wrong = null;
        draft.address = null;
        core.settings().set(ObdKeys.KIND, kind);
        draw();
    }
}
