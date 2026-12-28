/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.app.Activity;
import android.content.res.Resources;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

/** Stored, pending and permanent fault codes. They can be read, never cleared. */
final class FaultPanel extends ListPanel {
    private Map<String, String> meanings = Collections.emptyMap();
    private Cancel loading = Cancel.NONE;
    /** What the list shows now; the page is only built again when this changes. */
    private Object[] drawn;

    FaultPanel(Activity activity, Core core, Palette palette) {
        super(activity, core, palette);
    }

    @Override
    public void show() {
        Resources res = core.app().getResources();
        loading = core.exec().load(() -> CodeTexts.of(res.getStringArray(R.array.obd_code_texts)), map -> {
            meanings = map;
            drawn = null;
            refresh();
        }, e -> core.report("obd_texts", e));
        if (link().board().stored() == null) link().request(LinkRunner.Task.FAULTS);
    }

    @Override
    public void hide() {
        loading.cancel();
    }

    @Override
    public void refresh() {
        LinkBoard board = link().board();
        boolean reading = link().waiting(LinkRunner.Task.FAULTS);
        Object[] now = {board.phase(), reading, board.stored(), board.pending(), board.permanent()};
        if (drawn != null && Arrays.equals(drawn, now)) return;
        drawn = now;
        list.removeAllViews();
        line(string(R.string.obd_faults_note));
        if (reading) {
            line(string(board.phase() == Phase.CONNECTED ? R.string.obd_reading : R.string.obd_reads_later));
        } else {
            button(string(R.string.obd_read_again), false, () -> {
                link().request(LinkRunner.Task.FAULTS);
                refresh();
            });
        }
        if (board.stored() == null) return;
        group(R.string.obd_faults_stored, board.stored());
        group(R.string.obd_faults_pending, board.pending());
        group(R.string.obd_faults_permanent, board.permanent());
    }

    private void group(int titleRes, FaultCodes faults) {
        heading(string(titleRes));
        switch (faults.result) {
            case NOT_OFFERED:
                line(string(R.string.obd_faults_not_offered));
                return;
            case NO_ANSWER:
                line(string(R.string.obd_faults_no_answer));
                return;
            default:
                if (faults.codes.isEmpty()) line(string(R.string.obd_faults_none));
        }
        for (String code : faults.codes) {
            String text = meanings.get(code);
            if (text == null) {
                text = string(FaultCodes.generic(code) ? R.string.obd_code_unknown : R.string.obd_code_maker);
            }
            entry(code, text, palette.warning);
        }
    }
}
