package com.hadesvault.nexusdrive.info;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.WidgetState;
import com.hadesvault.nexusdrive.info.InfoKeys.CameraMode;

import java.util.Locale;

/** The camera card: a direct preview, a floating window over the card, or a card that opens the camera app. */
final class CameraWidget extends Panel {
    /** Android does not make windows smaller than this. */
    private static final int MIN_WINDOW_DP = 220;
    /** Below this height name and hint have three lines together, not four. */
    private static final int LOW_CARD_DP = 116;
    private static final long AUTO_PAUSE_MS = 1000;
    private static final long COVERED_MS = 3000;
    /** So often another app may take the camera before only a tap starts the preview again. */
    private static final int MAX_TAKEN = 3;

    // These outlive the widget, so that hiding and showing home does not become a loop of new tries.
    private static String blockedBy = "";
    private static String blockedId = "";
    private static int taken;
    private static long windowAt = -1;
    private static String windowResult = "not_used";

    private CameraMode mode;
    private String app = "";
    private String cameraId = "";
    private DirectView direct;
    private Card card;
    private CharSequence appName;
    private Drawable appIcon;
    private Cancel loading = Cancel.NONE;
    private Cancel auto = Cancel.NONE;

    static void collect(Core core, DiagnosticsSource.Out out) {
        out.code("camera_mode", core.settings().get(InfoKeys.CAMERA_MODE).name().toLowerCase(Locale.ROOT));
        out.flag("camera_app_chosen", !core.settings().get(InfoKeys.CAMERA_APP).isEmpty());
        out.flag("free_windows", FreeWindow.supported(core.app()));
        out.code("camera_window", windowResult);
        out.code("camera_stopped_by", blockedBy);
        out.number("camera_taken", taken);
    }

    @Override
    void start() {
        Settings s = core().settings();
        CameraMode wanted = s.get(InfoKeys.CAMERA_MODE);
        if (wanted == CameraMode.WINDOW && !FreeWindow.supported(core().app())) wanted = CameraMode.SHORTCUT;
        String id = s.get(InfoKeys.CAMERA_ID);
        String component = s.get(InfoKeys.CAMERA_APP);
        if (wanted != mode || !id.equals(cameraId) || !component.equals(app)) {
            reset();
            appName = null;
            appIcon = null;
        }
        mode = wanted;
        cameraId = id;
        app = component;
        host.keepBars(mode == CameraMode.WINDOW);
        if (mode == CameraMode.DIRECT) startDirect();
        else startCard();
    }

    @Override
    void stop() {
        loading.cancel();
        auto.cancel();
        if (direct != null) direct.end();
        if (windowAt >= 0 && Core.elapsed() - windowAt < COVERED_MS) windowResult = "home_hidden_soon_after";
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
                    () -> state(WidgetState.Status.OK, "direct"),
                    code -> host.guard(() -> directStopped(code)).run());
            if (!app.isEmpty()) {
                direct.setOnClickListener(v -> leaveDirect());
                direct.setContentDescription(c.getString(R.string.info_camera_open));
            }
            return direct;
        }
        card = new Card(c);
        fillCard();
        return card;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (host != null) host.keepBars(false);
        direct = null;
        card = null;
        appIcon = null;
    }

    // Direct preview

    private void startDirect() {
        if (cameraId.isEmpty()) {
            say(WidgetState.Status.NEEDS_SETUP, "no_camera_chosen", R.string.info_camera_choose_id,
                    R.string.info_set_up, this::openSettings);
        } else if (host.context().checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            say(WidgetState.Status.NEEDS_SETUP, "no_permission", R.string.info_camera_permission,
                    R.string.info_allow, () -> host.requestPermissions(Manifest.permission.CAMERA));
        } else if (!blockedBy.isEmpty() && blockedId.equals(cameraId)) {
            sayStopped(blockedBy);
        } else {
            openDirect();
        }
    }

    private void openDirect() {
        live(WidgetState.Status.WAITING, "opening");
        direct.begin();
    }

    private void directStopped(String code) {
        if (code.equals("taken")) taken++;
        // A busy camera may be free next time. Everything else needs a tap.
        boolean mayTryLater = code.equals("busy") || code.equals("taken") && taken < MAX_TAKEN;
        if (!mayTryLater) {
            blockedBy = code;
            blockedId = cameraId;
        }
        sayStopped(code);
    }

    private void sayStopped(String code) {
        int text = code.equals("busy") || code.equals("taken") ? R.string.info_camera_busy
                : code.equals("no_camera") ? R.string.info_camera_gone : R.string.info_camera_stopped;
        say(WidgetState.Status.ERROR, "direct_" + code, text, R.string.info_try_again, () -> {
            if (!visible) return;
            blockedBy = "";
            taken = 0;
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

    private void startCard() {
        if (app.isEmpty()) {
            say(WidgetState.Status.NEEDS_SETUP, "no_app", R.string.info_camera_choose, R.string.info_set_up,
                    this::openSettings);
            return;
        }
        live(WidgetState.Status.OK, mode == CameraMode.WINDOW ? "window" : "shortcut");
        PackageManager pm = core().app().getPackageManager();
        ComponentName name = ComponentName.unflattenFromString(app);
        loading = core().exec().load(() -> {
            if (name == null) throw new PackageManager.NameNotFoundException();
            ActivityInfo info = pm.getActivityInfo(name, 0);
            return new Object[]{info.loadLabel(pm), info.loadIcon(pm)};
        }, found -> host.guard(() -> {
            appName = (CharSequence) found[0];
            appIcon = (Drawable) found[1];
            fillCard();
            startAuto();
        }).run(), e -> {
            // The app is there, only its picture could not be loaded: the card works without it.
            if (e instanceof PackageManager.NameNotFoundException) sayMissing();
        });
    }

    private void startAuto() {
        Settings s = core().settings();
        if (mode != CameraMode.WINDOW || !s.get(InfoKeys.CAMERA_AUTO)) return;
        long boot = FreeWindow.bootCount(core().app());
        if (!CameraRules.autoOpen(true, boot, s.get(InfoKeys.CAMERA_AUTO_BOOT))) return;
        auto = core().exec().later(AUTO_PAUSE_MS, host.guard(() -> {
            // Saved first: if the window covers home, coming back must not open it again.
            s.set(InfoKeys.CAMERA_AUTO_BOOT, boot);
            openApp();
        }));
    }

    private void openApp() {
        if (!visible) return;
        auto.cancel();
        boolean ok;
        Rect bounds = mode == CameraMode.WINDOW ? bounds() : null;
        if (bounds != null) {
            ok = FreeWindow.open(host.context(), app, bounds);
            if (ok) {
                windowAt = Core.elapsed();
                windowResult = "opened";
            }
        } else {
            ok = Launch.app(host.context(), app, null);
        }
        if (!ok) sayMissing();
    }

    private Rect bounds() {
        View v = frame();
        WindowManager wm = (WindowManager) host.context().getSystemService(Context.WINDOW_SERVICE);
        if (wm == null) return null;
        DisplayMetrics screen = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(screen);
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        int[] w = CameraRules.window(at[0], at[1], v.getWidth(), v.getHeight(), screen.widthPixels,
                screen.heightPixels, Ui.dp(host.context(), MIN_WINDOW_DP));
        return w == null ? null : new Rect(w[0], w[1], w[2], w[3]);
    }

    private void sayMissing() {
        say(WidgetState.Status.NEEDS_SETUP, "app_missing", R.string.info_camera_missing, R.string.info_set_up,
                this::openSettings);
    }

    private void openSettings() {
        host.openSettings(InfoModule.CAMERA_SECTION);
    }

    private void fillCard() {
        if (card == null) return;
        card.name.setText(appName == null ? "" : appName);
        if (appIcon != null) {
            card.icon.setImageTintList(null);
            card.icon.setImageDrawable(appIcon);
        }
    }

    /** Icon, name of the app and what a tap does. */
    private final class Card extends LinearLayout {
        final ImageView icon;
        final TextView name;
        private final int low;

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int lines = MeasureSpec.getSize(heightSpec) < low ? 1 : 2;
            if (name.getMaxLines() != lines) name.setMaxLines(lines);
            super.onMeasure(widthSpec, heightSpec);
        }

        Card(Context c) {
            super(c);
            setGravity(Gravity.CENTER);
            int gap = Ui.dp(c, Ui.GAP);
            setPadding(gap, gap, gap, gap);
            setBackground(Ui.touchArea(c, 0, palette.text));
            setOnClickListener(v -> openApp());

            icon = new ImageView(c);
            icon.setImageResource(R.drawable.info_camera);
            icon.setImageTintList(ColorStateList.valueOf(palette.accent));
            int size = Ui.dp(c, 56);
            LayoutParams lp = new LayoutParams(size, size);
            lp.rightMargin = gap;
            addView(icon, lp);

            LinearLayout texts = new LinearLayout(c);
            texts.setOrientation(VERTICAL);
            name = Ui.text(c, palette.text, 20);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(name);
            TextView hint = Ui.text(c, palette.textDim, Ui.TEXT_MIN);
            hint.setText(mode == CameraMode.WINDOW ? R.string.info_camera_tap_window : R.string.info_camera_tap);
            hint.setMaxLines(2);
            hint.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(hint);
            low = Ui.dp(c, LOW_CARD_DP);
            addView(texts, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }
}
