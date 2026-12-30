/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.View;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Retry;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.radar.client.RadarContract;
import com.hadesvault.radar.ui.RadarPages;

/**
 * The live picture of the built-in Radar. Radar runs in a process of its own (see RadarProcess); the card binds the panel of
 * this app and lends it a surface while it can be seen. Radar opens the cameras and draws; the card draws nothing itself.
 * While there is nothing to show, the connection is let go, so that the process of Radar can end and free its memory;
 * RadarMemory knows what stands in the card then.
 */
final class RadarWidget extends Panel {
    /** Radar may start by itself some time after home. Later than this only a tap or its own word brings it back. */
    static final long REST_MS = 120_000;
    /** After Radar has said that it starts, some news must come. */
    private static final long NEWS_MS = 5000;

    /** Null while a message stands in the card. */
    private RadarView view;
    private Retry again;
    private Cancel rest = Cancel.NONE;
    /** Listens for the start of Radar while the card has let the connection go. */
    private BroadcastReceiver started;
    /** The message that stays while the card tries again without being asked, or null. */
    private RadarSign quiet;
    /** Radar was asked since the card came into view whether it wants to start by itself. */
    private boolean asked;
    /** The user has tapped "Start" while there was no connection. */
    private boolean startWanted;
    /** Radar has answered on this connection. */
    private boolean answered;

    @Override
    void start() {
        if (again == null) again = new Retry(core().exec()::later, 5000, 15000, 30000, 60000);
        again.reset();
        quiet = null;
        asked = false;
        startWanted = false;
        RadarMemory.ONE.shown();
        if (RadarProcess.otherRadar(host.context()) != null) {
            letGo(RadarSign.OTHER_APP);
        } else if (!RadarMemory.ONE.mustAsk(mayReadFiles())) {
            letGo(RadarMemory.ONE.known());
        } else {
            startWanted = RadarMemory.ONE.filesCame(mayReadFiles());
            quiet = startWanted ? null : RadarMemory.ONE.known();
            look();
        }
    }

    /** Radar reads the recorded video of the 360 app; a new permission is a reason to ask it at once. */
    private boolean mayReadFiles() {
        return core().app().checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** The one rule of Radar for "reads the video of a 360 app". From Android 13 on there is no such permission. */
    private boolean filesMissing() {
        return Build.VERSION.SDK_INT < 33 && !mayReadFiles() && View360.present(host.context());
    }

    /** Binds the panel and lends it the surface. */
    private void look() {
        if (!visible) return;
        listen(false);
        answered = false;
        RadarSign cover = quiet == null ? RadarSign.CONNECTING : quiet;
        live(cover.status, cover.code);
        view.begin(cover);
    }

    @Override
    void stop() {
        if (again != null) again.cancel();
        rest.cancel();
        rest = Cancel.NONE;
        listen(false);
        if (view != null) view.end();
    }

    @Override
    View content(Context c) {
        view = new RadarView(c, palette, state -> host.guard(() -> onState(state)).run(), this::tapped);
        return view;
    }

    @Override
    View message(Context c, String sentence, String button, Runnable onTap) {
        return new RadarCover(c, sentence, button, onTap);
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
        RadarSign sign = RadarSign.of(state, view.setUp(), filesMissing());
        if (sign == RadarSign.CONNECTING && quiet != null) return;
        answered = sign != RadarSign.CONNECTING && sign != RadarSign.ENDED;
        // Android has ended the process of Radar, or it was updated. When it was running it may come back, see StartOnce.
        if (sign == RadarSign.ENDED) asked = false;
        rest.cancel();
        rest = Cancel.NONE;
        if (!startWanted && RadarMemory.ONE.endsQuietly(sign)) {
            letGo(RadarSign.STOPPED);
            return;
        }
        if (answered) RadarMemory.ONE.files(mayReadFiles());
        RadarMemory.ONE.heard(sign);
        if (sign.link == RadarSign.Link.END) {
            letGo(sign);
            quiet = sign;
            again.soon(host.guard(this::look));
            return;
        }
        if (sign.link == RadarSign.Link.REST) {
            boolean wanted = startWanted;
            letGo(sign);
            if (wanted) tapped(sign);
            return;
        }
        // The reason stands until Radar answers again; "connecting" in between would only flicker.
        quiet = sign == RadarSign.ENDED ? sign : null;
        if (sign.link == RadarSign.Link.PICTURE) startWanted = false;
        if (sign == RadarSign.LIVE) again.reset();
        state(sign.status, sign.code);
        view.show(sign);
        if (sign == RadarSign.STOPPED) stopped();
    }

    private void stopped() {
        if (startWanted) {
            startWanted = false;
            startNow();
        } else if (!asked) {
            asked = true;
            view.startWithCar();
        }
        rest = core().exec().later(RadarMemory.ONE.rest(Core.elapsed(), REST_MS),
                host.guard(() -> letGo(RadarSign.STOPPED)));
    }

    /** Ends the connection and leaves only a message. */
    private void letGo(RadarSign sign) {
        stop();
        view = null;
        quiet = null;
        startWanted = false;
        say(sign.status, sign.code, sign.text, sign.button, () -> tapped(sign));
        if (sign.link != RadarSign.Link.END) listen(true);
    }

    private void tapped(RadarSign sign) {
        if (!visible) return;
        switch (sign.tap) {
            case START:
                if (view != null && answered) {
                    startNow();
                    break;
                }
                startWanted = true;
                quiet = null;
                if (view == null) look();
                else view.show(RadarSign.CONNECTING);
                break;
            case SET_UP:
                open(true);
                break;
            case FILES:
                host.requestPermissions(Manifest.permission.READ_EXTERNAL_STORAGE);
                break;
            case OTHER_APP:
                host.start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", RadarContract.PACKAGE, null)));
                break;
            default:
                open(false);
        }
    }

    /** When something is missing, such as a permission, the pages of Radar say so and ask for it. */
    private void startNow() {
        RadarView from = view;
        RadarMemory.ONE.starts();
        from.startNow(done -> host.guard(() -> {
            if (!visible || view != from) return;
            if (!done) {
                open(false);
            } else if (from.shown() == RadarSign.STOPPED) {
                // Any news ends this wait. Without news the panel is dead, so open it again.
                rest.cancel();
                rest = core().exec().later(NEWS_MS, host.guard(() -> {
                    from.end();
                    look();
                }));
            }
        }).run());
    }

    private void open(boolean setUp) {
        RadarMemory.ONE.opensPages();
        host.start(RadarPages.intent(host.context(), palette.night, setUp));
    }

    /** The flag is unknown before Android 13. There another app could send this too; the card would only look once. */
    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void listen(boolean on) {
        Context c = core().app();
        if (!on) {
            if (started != null) c.unregisterReceiver(started);
            started = null;
            return;
        }
        if (started != null) return;
        started = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (started == this) host.guard(RadarWidget.this::look).run();
            }
        };
        IntentFilter f = new IntentFilter(RadarProcess.STARTED);
        if (Build.VERSION.SDK_INT >= 33) c.registerReceiver(started, f, Context.RECEIVER_NOT_EXPORTED);
        else c.registerReceiver(started, f);
    }
}
