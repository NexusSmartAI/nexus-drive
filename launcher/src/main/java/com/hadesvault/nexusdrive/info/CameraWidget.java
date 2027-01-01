/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.FreeWindow;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Retry;
import com.hadesvault.nexusdrive.core.Reversing;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.core.Views;
import com.hadesvault.radar.core.source.CameraGuard;
import com.hadesvault.nexusdrive.core.WidgetState;
import com.hadesvault.nexusdrive.info.InfoKeys.CameraMode;
import com.hadesvault.nexusdrive.info.InfoKeys.WindowTrial;

import java.lang.ref.WeakReference;
import java.util.Locale;

/** The camera card: a direct preview, a floating window over the card, or a card that opens the camera app. */
final class CameraWidget extends Panel {
    /** The window opens by itself only after home was quiet, with all cameras free, in two looks in a row. */
    private static final long LOOK_MS = 3000;
    private static final int QUIET_LOOKS = 2;
    private static final int MOST_LOOKS = 40;
    private static final int PLACE_TIMES = 3;
    /** A camera that has just appeared gets this time to start. */
    private static final long APPEARED_MS = 5000;
    /** After running so long, earlier troubles of the direct preview do not count any more. */
    private static final long GOOD_RUN_MS = 60000;

    // These outlive the widget, so that hiding and showing home does not become a loop of new tries.
    private static final CameraTrouble TROUBLE = new CameraTrouble();
    /** The home screen for which the window has opened by itself, and how long the player had slept then. */
    private static WeakReference<Context> openedFor = new WeakReference<>(null);
    private static long sleptThen;
    private static long windowAt = -1;
    private static String windowResult = "not_used";

    private CameraMode mode;
    /** The window is wanted, but it has covered the screen, so the card only opens the app after a tap. */
    private boolean windowOff;
    private String app = "";
    private String cameraId = "";
    private DirectView direct;
    private CameraCard card;
    private CharSequence appName;
    /** No app is chosen, or it cannot be found: the card leads to the settings. */
    private boolean none;
    /** The window did not open by itself, because a camera was in use all the time. */
    private boolean busy;
    /** This start of home has been counted for the note about the window. */
    private Boolean placeHint;
    private Cancel loading = Cancel.NONE;
    private Cancel auto = Cancel.NONE;
    private Cancel trying = Cancel.NONE;
    private Cancel judging = Cancel.NONE;
    private Retry missing;
    /** What the card shows of the views of Radar. */
    private final ViewHold hold = new ViewHold();
    private Cancel news = Cancel.NONE;
    private Cancel holding = Cancel.NONE;
    private CameraWatch watch;
    private CameraWatch arrival;
    private long runningSince = -1;

    static void collect(Core core, DiagnosticsSource.Out out) {
        out.code("camera_mode", core.settings().get(InfoKeys.CAMERA_MODE).name().toLowerCase(Locale.ROOT));
        out.flag("camera_app_chosen", !core.settings().get(InfoKeys.CAMERA_APP).isEmpty());
        out.flag("free_windows", FreeWindow.supported(core.app()));
        out.code("camera_window", windowResult);
        out.code("camera_stopped_by", TROUBLE.code());
        out.number("camera_troubles", TROUBLE.tries());
        out.code("camera_window_trial", core.settings().get(InfoKeys.CAMERA_WINDOW).name().toLowerCase(Locale.ROOT));
    }

    @Override
    void start() {
        news.cancel();
        news = core().radarNews().listen(host.guard(this::heard));
        heard();
        Settings s = core().settings();
        chooseKnownApp(s);
        CameraMode wanted = CameraRules.mode(s.get(InfoKeys.CAMERA_MODE), View360.present(core().app()));
        boolean off = false;
        if (wanted == CameraMode.WINDOW) {
            boolean possible = FreeWindow.supported(core().app());
            off = possible && s.get(InfoKeys.CAMERA_WINDOW) == WindowTrial.FULL_SCREEN;
            if (off || !possible) wanted = CameraMode.SHORTCUT;
        }
        String id = s.get(InfoKeys.CAMERA_ID);
        String component = s.get(InfoKeys.CAMERA_APP);
        if (wanted != mode || off != windowOff || !id.equals(cameraId) || !component.equals(app)) {
            reset();
            appName = null;
        }
        mode = wanted;
        windowOff = off;
        cameraId = id;
        app = component;
        host.keepBars(mode == CameraMode.WINDOW);
        if (mode == CameraMode.DIRECT) startDirect();
        else startCard(true);
        judgeLater();
    }

    /** Saves one step on a player with the 360 app that we know. */
    private void chooseKnownApp(Settings s) {
        if (s.get(InfoKeys.CAMERA_APP_FOUND) || !View360.present(core().app())) return;
        String found = View360.component(core().app());
        if (found.isEmpty()) return;
        s.set(InfoKeys.CAMERA_APP_FOUND, true);
        if (s.get(InfoKeys.CAMERA_APP).isEmpty()) s.set(InfoKeys.CAMERA_APP, found);
    }

    @Override
    void stop() {
        news.cancel();
        holding.cancel();
        loading.cancel();
        endAuto();
        endTrying();
        judging.cancel();
        if (missing != null) missing.cancel();
        if (direct != null) direct.end();
        runningSince = -1;
        if (host.homeVisible()) return;
        // What the user does on home is no sign: then home is hidden by something else.
        if (windowAt >= 0 && host.untouchedSince(windowAt)) {
            Settings s = core().settings();
            WindowTrial before = s.get(InfoKeys.CAMERA_WINDOW);
            WindowTrial after = CameraRules.homeWent(before, Core.elapsed() - windowAt);
            if (after != before) {
                windowResult = "home_hidden_soon_after";
                s.set(InfoKeys.CAMERA_WINDOW, after);
            }
        }
        windowAt = -1;
    }

    @Override
    public void theme(com.hadesvault.nexusdrive.core.Palette palette) {
        boolean again = visible;
        if (again) stop();
        super.theme(palette);
        if (again) start();
    }

    @Override
    View content(Context c) {
        direct = null;
        card = null;
        if (mode == CameraMode.DIRECT) {
            direct = new DirectView(c, palette, core().exec(), cameraId,
                    () -> {
                        runningSince = Core.elapsed();
                        TROUBLE.running();
                        state(WidgetState.Status.OK, "direct");
                    },
                    code -> host.guard(() -> directStopped(code)).run());
            if (!app.isEmpty()) {
                direct.setOnClickListener(v -> leaveDirect());
                direct.setContentDescription(c.getString(R.string.info_camera_open));
            }
            return direct;
        }
        card = new CameraCard(c, palette, placeHint() ? host::keepsPlace : () -> false, this::art, this::tapped);
        card.views(hold.shown());
        fillCard();
        return card;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (host != null) host.keepBars(false);
        direct = null;
        card = null;
    }

    // The views of Radar

    private void heard() {
        views(hold.says(core().radarNews().views(), Core.elapsed()));
    }

    private void views(boolean changed) {
        holding.cancel();
        long left = hold.left(Core.elapsed());
        if (left >= 0) holding = core().exec().later(left, host.guard(() -> views(hold.look(Core.elapsed()))));
        if (!changed || card == null) return;
        card.views(hold.shown());
        fillCard();
    }

    /** The same as the drawing, in words. */
    private String spokenViews() {
        Context c = host.context();
        Views v = hold.shown();
        if (v.unknown()) return c.getString(R.string.info_views_unknown);
        StringBuilder out = new StringBuilder();
        add(out, c, v, Views.View.NOT, R.string.info_views_not);
        add(out, c, v, Views.View.STARTING, R.string.info_views_starting);
        add(out, c, v, Views.View.PARTLY, R.string.info_views_partly);
        add(out, c, v, Views.View.YES, R.string.info_views_watched);
        return out.toString();
    }

    private static void add(StringBuilder out, Context c, Views v, Views.View which, int words) {
        StringBuilder sides = new StringBuilder();
        for (RadarNews.Side s : RadarNews.Side.values()) {
            if (s == RadarNews.Side.UNKNOWN || v.at(s) != which) continue;
            if (sides.length() > 0) sides.append(", ");
            sides.append(c.getString(s == RadarNews.Side.FRONT ? R.string.info_views_front : s == RadarNews.Side.REAR
                    ? R.string.info_views_rear : s == RadarNews.Side.LEFT ? R.string.info_views_left : R.string.info_views_right));
        }
        if (sides.length() == 0) return;
        if (out.length() > 0) out.append(". ");
        out.append(c.getString(words, sides));
    }

    // Direct preview

    private void startDirect() {
        if (cameraId.isEmpty()) {
            say(WidgetState.Status.NEEDS_SETUP, "no_camera_chosen", R.string.info_camera_choose_id,
                    R.string.info_set_up, this::openSettings);
        } else if (CameraGuard.forbidden(core().app())) {
            // Chosen by an older version, or the owner has taken it back.
            say(WidgetState.Status.NEEDS_SETUP, "not_allowed_here", R.string.info_camera_closed,
                    R.string.info_set_up, this::openSettings);
        } else if (host.context().checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            say(WidgetState.Status.NEEDS_SETUP, "no_permission", R.string.info_camera_permission,
                    R.string.info_allow, () -> host.requestPermissions(Manifest.permission.CAMERA));
        } else if (TROUBLE.left(cameraId, Core.elapsed(), slept()) != 0) {
            sayStopped(TROUBLE.code());
            tryLater();
        } else {
            openDirect();
        }
    }

    private void openDirect() {
        if (reversing()) {
            directStopped("reversing");
            return;
        }
        live(WidgetState.Status.WAITING, "opening");
        direct.begin();
    }

    private static boolean reversing() {
        return Reversing.now() == Reversing.State.YES;
    }

    private void directStopped(String code) {
        boolean wasGood = runningSince >= 0 && Core.elapsed() - runningSince >= GOOD_RUN_MS;
        runningSince = -1;
        TROUBLE.stopped(cameraId, code, wasGood, Core.elapsed(), slept());
        sayStopped(code);
        tryLater();
    }

    /** Waits for the next try, and also for a camera that is plugged in or switched on before. */
    private void tryLater() {
        endTrying();
        long left = TROUBLE.left(cameraId, Core.elapsed(), slept());
        if (!visible || left < 0) return;
        trying = core().exec().later(left, host.guard(() -> {
            endTrying();
            if (visible) openDirect();
        }));
        if (left <= APPEARED_MS || !TROUBLE.code().equals("no_camera")) return;
        arrival = new CameraWatch(core().app(), id -> host.guard(() -> {
            if (arrival == null || !id.equals(cameraId)) return;
            TROUBLE.appeared(Core.elapsed(), APPEARED_MS);
            tryLater();
        }).run());
    }

    private void endTrying() {
        trying.cancel();
        trying = Cancel.NONE;
        if (arrival != null) arrival.end();
        arrival = null;
    }

    private void sayStopped(String code) {
        if (code.equals("reversing")) {
            say(WidgetState.Status.WAITING, "reversing", R.string.info_camera_reversing, 0, null);
            return;
        }
        int text = code.equals("busy") || code.equals("taken") ? R.string.info_camera_busy
                : code.equals("no_camera") ? R.string.info_camera_gone : R.string.info_camera_stopped;
        say(WidgetState.Status.ERROR, "direct_" + code, text, R.string.info_try_again, () -> {
            if (!visible) return;
            TROUBLE.clear();
            endTrying();
            openDirect();
        });
    }

    /** The camera app may need the same camera, so ours is closed before the app starts. */
    private void leaveDirect() {
        direct.end();
        if (Launch.app(host.context(), app, null)) {
            say(WidgetState.Status.WAITING, "camera_app_open", R.string.info_camera_paused, R.string.info_try_again,
                    () -> {
                        if (visible) openDirect();
                    });
        } else {
            sayMissing();
        }
    }

    // Card and floating window

    private void startCard(boolean fresh) {
        if (app.isEmpty()) {
            showNone("no_app");
            return;
        }
        if (missing == null) missing = new Retry(core().exec()::later, 5000, 15000, 30000, 60000);
        if (fresh) {
            missing.reset();
            showCard();
        }
        PackageManager pm = core().app().getPackageManager();
        ComponentName name = ComponentName.unflattenFromString(app);
        loading = core().exec().load(() -> {
            if (name == null) throw new PackageManager.NameNotFoundException();
            ActivityInfo info = pm.getActivityInfo(name, 0);
            return info.loadLabel(pm);
        }, found -> host.guard(() -> {
            appName = found;
            missing.reset();
            showCard();
            startAuto();
        }).run(), e -> {
            // The app is there, only its picture could not be loaded: the card works without it.
            if (!(e instanceof PackageManager.NameNotFoundException)) return;
            sayMissing();
            // On a memory card, or just being updated: it may come back.
            missing.soon(host.guard(() -> {
                if (visible) startCard(false);
            }));
        });
    }

    private void showCard() {
        none = false;
        busy = false;
        live(WidgetState.Status.OK, mode == CameraMode.WINDOW ? "window" : "shortcut");
        fillCard();
    }

    /** Once for each start of home the window opens without a tap, but only while nothing uses a camera. */
    private void startAuto() {
        endAuto();
        if (mode != CameraMode.WINDOW || !mayOpenItself()) return;
        watch = new CameraWatch(core().app(), null);
        lookLater(0, 0);
    }

    private void endAuto() {
        auto.cancel();
        auto = Cancel.NONE;
        if (watch != null) watch.end();
        watch = null;
    }

    private boolean mayOpenItself() {
        Settings s = core().settings();
        boolean used = openedFor.get() == host.context() && slept() - sleptThen < CameraTrouble.SLEPT_MS;
        return CameraRules.autoOpen(s.get(InfoKeys.CAMERA_AUTO), s.get(InfoKeys.CAMERA_WINDOW), used,
                FreeWindow.bootCount(core().app()), s.get(InfoKeys.CAMERA_AUTO_BOOT), Core.elapsed(),
                s.get(InfoKeys.CAMERA_AUTO_AT));
    }

    /** How long the player has slept since it was started. */
    private static long slept() {
        return SystemClock.elapsedRealtime() - SystemClock.uptimeMillis();
    }

    private void lookLater(int looks, int quiet) {
        auto = core().exec().later(LOOK_MS, host.guard(() -> {
            if (watch == null) return;
            // Without the focus something else lies over home, for example the reversing picture of the player.
            int now = watch.inUse() || reversing() || !frame().hasWindowFocus() ? 0 : quiet + 1;
            if (now >= QUIET_LOOKS) openItself();
            else if (looks < MOST_LOOKS) lookLater(looks + 1, now);
            else {
                busy = watch.inUse();
                endAuto();
                fillCard();
            }
        }));
    }

    private void openItself() {
        endAuto();
        if (!visible || reversing() || !mayOpenItself()) return;
        // Saved first: whatever happens now, it does not happen again soon.
        Settings s = core().settings();
        s.set(InfoKeys.CAMERA_AUTO_BOOT, FreeWindow.bootCount(core().app()));
        s.set(InfoKeys.CAMERA_AUTO_AT, Core.elapsed());
        openedFor = new WeakReference<>(host.context());
        sleptThen = slept();
        openApp();
    }

    private void openApp() {
        if (!visible) return;
        endAuto();
        busy = false;
        fillCard();
        boolean ok;
        Rect bounds = mode == CameraMode.WINDOW ? FreeWindow.over(frame()) : null;
        ComponentName name = ComponentName.unflattenFromString(app);
        if (bounds != null && name != null) {
            // Set before: Android may hide home at once.
            windowAt = Core.elapsed();
            ok = FreeWindow.open(host.context(), new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER).setComponent(name), bounds);
            if (ok) {
                windowResult = "opened";
                judgeLater();
            } else {
                windowAt = -1;
            }
        } else {
            ok = Launch.app(host.context(), app, null);
        }
        if (!ok) sayMissing();
    }

    private void judgeLater() {
        judging.cancel();
        long left = windowAt < 0 ? -1 : windowAt + CameraRules.PROOF_MS - Core.elapsed();
        if (left > 0) judging = core().exec().later(left, host.guard(this::judge));
    }

    /** Home is still there, and another window has the focus: that is how it should be. */
    private void judge() {
        if (!visible || frame().hasWindowFocus() || !host.untouchedSince(windowAt)) return;
        windowResult = "works";
        core().settings().set(InfoKeys.CAMERA_WINDOW, WindowTrial.WORKS);
    }

    private void sayMissing() {
        endAuto();
        showNone("app_missing");
    }

    /** The same drawing, with "Choose app" below it. */
    private void showNone(String code) {
        if (mode == CameraMode.DIRECT) {
            say(WidgetState.Status.NEEDS_SETUP, code, R.string.info_camera_missing, R.string.info_set_up, this::openSettings);
            return;
        }
        none = true;
        live(WidgetState.Status.NEEDS_SETUP, code);
        fillCard();
    }

    private void tapped() {
        if (none) openSettings();
        else openApp();
    }

    /** The sign for the window of the 360 app: on the first three starts of home, and only where that window has room. */
    private boolean placeHint() {
        if (placeHint == null) {
            Settings s = core().settings();
            long seen = s.get(InfoKeys.CAMERA_PLACE_SEEN);
            placeHint = mode == CameraMode.SHORTCUT && View360.is(app) && s.get(InfoKeys.CAMERA_PLACE_HINT) && seen < PLACE_TIMES;
            if (placeHint) s.set(InfoKeys.CAMERA_PLACE_SEEN, seen + 1);
        }
        return placeHint;
    }

    private void openSettings() {
        host.openSettings(InfoModule.CAMERA_SECTION);
    }

    private void fillCard() {
        if (card == null) return;
        Context c = host.context();
        // Only what differs from the usual tap is written out.
        int note = none ? 0 : busy ? R.string.info_camera_tap_window_busy : windowOff ? R.string.info_camera_tap_window_off : 0;
        String more = note == 0 ? "" : c.getString(note);
        if (none) {
            card.show(c.getString(R.string.info_phone_choose_button), false, more,
                    c.getString(app.isEmpty() ? R.string.info_camera_choose : R.string.info_camera_missing) + " " + spokenViews());
            return;
        }
        boolean round = View360.is(app);
        CharSequence name = appName == null ? "" : appName;
        card.show(round ? c.getString(R.string.info_camera_360) : name, round, more, name + ". " + (note != 0 ? more
                : c.getString(mode == CameraMode.WINDOW ? R.string.info_camera_tap_window : R.string.info_camera_tap)) + ". " + spokenViews());
    }
}
