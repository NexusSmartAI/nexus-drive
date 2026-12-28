/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Exec;
import com.hadesvault.nexusdrive.core.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Shows the diagnostics text and saves it as a file, because these players often have no other way out. */
public final class DiagnosticsActivity extends NexusActivity {
    private static final int SAVE = 1;
    private static final String FILE_NAME = "nexus-drive-diagnostics.txt";

    private TextView result;
    private TextView preview;
    private Cancel loading = Cancel.NONE;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        PageView page = new PageView(this, palette(), getString(R.string.home_diagnostics_title), true);
        page.text(getString(R.string.home_diagnostics_text));
        page.button(getString(R.string.home_diagnostics_save), true, this::pick);
        result = page.text("");
        result.setTextColor(palette().text);
        page.button(getString(R.string.home_diagnostics_clear), false, this::askClear);
        page.heading(getString(R.string.home_diagnostics_preview));
        preview = page.text(getString(R.string.home_diagnostics_loading));
        preview.setTypeface(Typeface.MONOSPACE);
        preview.setTextSize(16);
        preview.setTextIsSelectable(true);
        setContent(page);
    }

    @Override
    protected void onStart() {
        super.onStart();
        load(0);
    }

    @Override
    protected void onStop() {
        loading.cancel();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Sheet.closeAll(this);
        super.onDestroy();
    }

    private void load(long delayMs) {
        loading.cancel();
        Exec exec = core().exec();
        loading = exec.later(delayMs, () -> {
            String state = core().diagnosticsState();
            loading = exec.load(() -> core().diagnostics(state), preview::setText, this::failed);
        });
    }

    private void pick() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TITLE, FILE_NAME);
        try {
            startActivityForResult(i, SAVE);
        } catch (ActivityNotFoundException | SecurityException e) {
            // Some players come without the system file picker.
            saveInAppFolder();
        }
    }

    @Override
    protected void onActivityResult(int code, int answer, Intent data) {
        super.onActivityResult(code, answer, data);
        Uri target = data == null ? null : data.getData();
        if (code != SAVE || answer != RESULT_OK || target == null) return;
        save(state -> {
            // "wt" also shortens an older file that the user has chosen to replace.
            try (OutputStream out = getApplicationContext().getContentResolver().openOutputStream(target, "wt")) {
                if (out == null) throw new IOException("no stream");
                write(out, state);
            }
            return "";
        });
    }

    private void saveInAppFolder() {
        save(state -> {
            File folder = getApplicationContext().getExternalFilesDir(null);
            if (folder == null) throw new IOException("no storage");
            File file = new File(folder, FILE_NAME);
            try (OutputStream out = new FileOutputStream(file)) {
                write(out, state);
            }
            return file.getPath();
        });
    }

    private interface Saver {
        /** @return the place to tell the user, or empty when the user has chosen it */
        String save(String state) throws IOException;
    }

    /** Goes on when the screen is hidden, so that the file is always complete. */
    private void save(Saver saver) {
        result.setText(R.string.home_diagnostics_saving);
        String state = core().diagnosticsState();
        core().exec().load(() -> saver.save(state), place -> result.setText(place.isEmpty()
                ? getString(R.string.home_diagnostics_saved)
                : getString(R.string.home_diagnostics_saved_at, place)), this::failed);
    }

    private void write(OutputStream out, String state) throws IOException {
        out.write(core().diagnostics(state).getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    private void failed(Exception e) {
        core().report("diagnostics", e);
        result.setText(R.string.home_diagnostics_failed);
    }

    private void askClear() {
        new Sheet(this, palette(), getString(R.string.home_diagnostics_clear))
                .text(getString(R.string.home_diagnostics_clear_text))
                .button(getString(R.string.home_cancel), false, true, () -> { })
                .button(getString(R.string.home_delete), true, true, () -> {
                    core().clearFaults();
                    load(400);
                })
                .show();
    }
}
