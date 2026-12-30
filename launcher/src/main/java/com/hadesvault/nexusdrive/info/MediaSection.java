/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;

import java.util.Arrays;
import java.util.List;

/** Settings of the now playing card: only the access that Android asks for. */
final class MediaSection implements SettingsSection {
    @Override
    public String id() {
        return InfoModule.MEDIA_SECTION;
    }

    @Override
    public int titleRes() {
        return R.string.info_media_title;
    }

    @Override
    public int iconRes() {
        return R.drawable.info_media;
    }

    @Override
    public int order() {
        return 310;
    }

    @Override
    public boolean everyday() {
        return false;
    }

    @Override
    public List<Row> rows(RowHost host) {
        Context c = host.activity();
        boolean on = MediaLink.allowed(c);
        return Arrays.asList(
                Row.info(c.getString(on ? R.string.info_media_on : R.string.info_media_off),
                        c.getString(R.string.info_media_why)),
                Row.action(c.getString(R.string.info_media_open), c.getString(R.string.info_media_open_note), () -> {
                    if (!Launch.start(c, MediaWidget.accessSettings())) {
                        host.message(c.getString(R.string.info_media_no_screen));
                    }
                }));
    }
}
