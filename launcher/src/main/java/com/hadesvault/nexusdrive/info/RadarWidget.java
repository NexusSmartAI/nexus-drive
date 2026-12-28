/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.widget.Toast;

import com.hadesvault.nexusdrive.core.FreeWindow;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Retry;
import com.hadesvault.radar.client.RadarContract;
import com.hadesvault.radar.client.RadarPanel;

/**
 * The live panel of the separate app NexusRadar. Radar opens the cameras and draws; this card only lends it a surface
 * while it can be seen. Without Radar there is neither a surface nor a connection; the card then only looks now and
 * then whether Radar has come.
 */
final class RadarWidget extends Panel {
    private static final String PAGE = "https://github.com/NexusSmartAI/nexus-radar/releases";

    /** Null while a message stands in the card. */
    private RadarView view;
    private Retry again;
    /** The message that stays while the card tries again without being asked, or null. */
    private RadarSign quiet;

    static boolean installed(Context c) {
        return absent(c) == null;
    }

    /** Why Radar cannot be asked, or null when it is there. */
    private static RadarSign absent(Context c) {
        try {
            return c.getPackageManager().getApplicationInfo(RadarContract.PACKAGE, 0).enabled
                    ? null : RadarSign.DISABLED;
        } catch (PackageManager.NameNotFoundException e) {
            return RadarSign.MISSING;
        }
    }

    @Override
    void start() {
        if (again == null) again = new Retry(core().exec()::later, 5000, 15000, 30000, 60000);
        again.reset();
        quiet = null;
        look();
    }

    /** Asks Radar, if it is there. */
    private void look() {
        if (!visible) return;
        RadarSign absent = absent(core().app());
        if (absent != null) {
            finish(absent);
            return;
        }
        // It has just been installed or enabled: the old message would be wrong.
        if (quiet == RadarSign.MISSING || quiet == RadarSign.DISABLED) quiet = null;
        RadarSign cover = quiet == null ? RadarSign.CONNECTING : quiet;
        live(cover.status, cover.code);
        view.begin(cover);
    }

    @Override
    void stop() {
        if (again != null) again.cancel();
        if (view != null) view.end();
    }

    @Override
    View content(Context c) {
        view = new RadarView(c, palette, state -> host.guard(() -> onState(state)).run(), this::tapped);
        return view;
    }

    @Override
    public void theme(Palette palette) {
        boolean restart = visible;
        if (restart) stop();
        super.theme(palette);
        if (restart) start();
    }

    @Override
    public void destroy() {
        super.destroy();
        view = null;
    }

    private void onState(int state) {
        if (!visible || view == null) return;
        // Asked only when the helper could not connect, not with each state.
        RadarSign absent = state == RadarPanel.STATE_NOT_INSTALLED ? absent(core().app()) : null;
        RadarSign sign = absent != null ? absent : RadarSign.of(state, true);
        if (sign == RadarSign.CONNECTING && quiet != null) return;
        if (sign.link == RadarSign.Link.END) {
            finish(sign);
            return;
        }
        quiet = null;
        if (sign == RadarSign.LIVE) again.reset();
        state(sign.status, sign.code);
        view.show(sign);
        startOnce(sign);
    }

    /** Saved before the start, so that a new process of the launcher does not start Radar again. */
    private void startOnce(RadarSign sign) {
        if (!RadarStart.counts(sign)) return;
        long boot = FreeWindow.bootCount(core().app());
        long last = core().settings().get(InfoKeys.RADAR_BOOT);
        if (boot == last) return;
        core().settings().set(InfoKeys.RADAR_BOOT, boot);
        if (RadarStart.now(sign, boot, last)) startRadar(false);
    }

    /** Lets Radar go and leaves only a message. After a pause the card looks again, behind the same message. */
    private void finish(RadarSign sign) {
        stop();
        view = null;
        quiet = sign;
        say(sign.status, sign.code, sign.text, sign.button, () -> tapped(sign));
        again.soon(host.guard(this::look));
    }

    private void tapped(RadarSign sign) {
        if (!visible) return;
        switch (sign.tap) {
            case GET:
                if (!host.start(new Intent(Intent.ACTION_VIEW, Uri.parse(PAGE)))) {
                    Toast.makeText(host.context(), PAGE, Toast.LENGTH_LONG).show();
                }
                break;
            case ENABLE:
                host.start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", RadarContract.PACKAGE, null)));
                break;
            case APPROVE:
                // Home hides and shows this card after the answer, and that asks Radar again.
                if (!host.startAndReturn(RadarPanel.approveIntent())) start();
                break;
            case START:
                startRadar(true);
                break;
            default:
                openRadar();
                break;
        }
    }

    /** Radar itself decides; its owner must have switched on "Start with the car" there. */
    private void startRadar(boolean tapped) {
        RadarView asked = view;
        if (asked == null) return;
        asked.startRadar(started -> host.guard(() -> {
            if (!started && tapped && visible && view == asked) openRadar();
        }).run());
    }

    private void openRadar() {
        Intent radar = RadarPanel.radarIntent(core().app());
        if (radar != null && host.start(radar)) return;
        RadarSign absent = absent(core().app());
        finish(absent == null ? RadarSign.UNAVAILABLE : absent);
    }
}
