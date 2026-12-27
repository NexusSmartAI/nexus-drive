package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.radar.client.RadarContract;
import com.hadesvault.radar.client.RadarPanel;

/**
 * The live panel of the separate app Nexus Radar. Radar opens the cameras and draws; this card only lends it a surface
 * while it can be seen. Without Radar there is neither a surface nor a connection, and nothing is tried again by itself.
 */
final class RadarWidget extends Panel {
    /** Null while a message stands in the card. */
    private RadarView view;

    static boolean installed(Context c) {
        try {
            return c.getPackageManager().getApplicationInfo(RadarContract.PACKAGE, 0).enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    @Override
    void start() {
        if (!installed(core().app())) {
            finish(RadarSign.MISSING);
            return;
        }
        live(RadarSign.CONNECTING.status, RadarSign.CONNECTING.code);
        view.begin();
    }

    @Override
    void stop() {
        if (view != null) view.end();
    }

    @Override
    View content(Context c) {
        view = new RadarView(c, palette, state -> host.guard(() -> onState(state)).run(), this::openRadar);
        return view;
    }

    @Override
    public void theme(Palette palette) {
        boolean again = visible;
        if (again) stop();
        super.theme(palette);
        if (again) start();
    }

    @Override
    public void destroy() {
        super.destroy();
        view = null;
    }

    private void onState(int state) {
        if (!visible || view == null) return;
        // Asked only when the helper could not connect, not with each state.
        boolean there = state != RadarPanel.STATE_NOT_INSTALLED || installed(core().app());
        RadarSign sign = RadarSign.of(state, there);
        if (sign.link == RadarSign.Link.END) {
            finish(sign);
            return;
        }
        state(sign.status, sign.code);
        view.show(sign);
    }

    /** Lets Radar go and leaves only a message. */
    private void finish(RadarSign sign) {
        stop();
        view = null;
        say(sign.status, sign.code, sign.text, sign.button, () -> tapped(sign.tap));
    }

    private void tapped(RadarSign.Tap tap) {
        if (!visible) return;
        if (tap == RadarSign.Tap.TRY_AGAIN) start();
        else if (tap == RadarSign.Tap.OPEN) openRadar();
        // Home hides and shows this card after the answer, and that asks Radar again.
        else if (!host.startAndReturn(RadarPanel.approveIntent())) start();
    }

    private void openRadar() {
        if (!visible) return;
        Intent radar = RadarPanel.radarIntent(core().app());
        if (radar != null && host.start(radar)) return;
        finish(installed(core().app()) ? RadarSign.UNAVAILABLE : RadarSign.MISSING);
    }
}
