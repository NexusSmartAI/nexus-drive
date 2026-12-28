/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.Process;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/**
 * The home screen. The first frame holds clock and dock; widgets, apps and icons follow after it.
 * It hides the system bars to have room for all cards; a swipe from the edge shows them for a moment.
 */
public final class HomeActivity extends NexusActivity {
    private static final int ASK_WIDGET = 1;
    private static final int ASK_APP = 2;
    @SuppressWarnings("deprecation") // The replacement exists only from Android 11 on; these still work there.
    private static final int NO_BARS = View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
    /** The one that lives now. */
    private static HomeActivity newest;

    private final PermissionAsk permissions = new PermissionAsk();
    private FrameLayout root;
    private StripView strip;
    private DockView dock;
    private HomePane pane;
    private WidgetDeck deck;
    private DrawerView drawer;
    private AppMenu menu;
    private AppRepo repo;
    private Connections connections;
    private Cancel apps = Cancel.NONE;
    private Cancel lights = Cancel.NONE;
    private Cancel afterFrame = Cancel.NONE;
    private boolean framed;
    private boolean started;
    private boolean firstRunOffered;
    private boolean keepBars;
    private int density;
    private long touchedAt = -1;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // Android keeps a home screen opened by its icon apart from the one of the home key. One is enough.
        if (newest != null && newest != this) {
            // The welcome page may still be open above the old one.
            if (newest.firstRunOffered) core().settings().set(HomeKeys.FIRST_RUN_DONE, true);
            newest.finishAndRemoveTask();
        }
        newest = this;
        density = getResources().getConfiguration().densityDpi;
        repo = AppRepo.get(core());
        menu = new AppMenu(this, core(), this::appsChanged);
        deck = new WidgetDeck(this, core());
        strip = new StripView(this, palette());
        dock = new DockView(this, core(), palette(), new DockActions());
        pane = new HomePane(this, strip, dock, deck);
        connections = new Connections(core(), this::showStatus);
        root = new FrameLayout(this);
        root.addView(pane);
        setContent(root);
        bars(palette());
        afterFirstFrame();
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        strip.name(core().settings().get(CoreKeys.CAR_NAME));
        strip.tick();
        arrange();
        deck.started(true);
        lights = core().status().listen(this::showStatus);
        if (framed) {
            startServices();
            offerFirstRun();
        }
    }

    @Override
    protected void onStop() {
        started = false;
        deck.started(false);
        apps.cancel();
        lights.cancel();
        connections.stop();
        core().registry().homeHidden(this);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        afterFrame.cancel();
        Sheet.closeAll(this);
        if (drawer != null) drawer.closed();
        deck.destroy();
        if (newest == this) newest = null;
        super.onDestroy();
    }

    /** A dialog or the keyboard may have brought the bars back. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) bars(palette());
    }

    /** The home key was pressed while home is already in front. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Sheet.closeAll(this);
        closeDrawer();
        pane.toTop();
    }

    /** Home is the last screen: back only closes the drawer. */
    @Override
    public void onBackPressed() {
        closeDrawer();
    }

    @Override
    public void onConfigurationChanged(Configuration now) {
        super.onConfigurationChanged(now);
        // Sizes in the views depend on the density. A new size or rotation needs only a new layout.
        if (now.densityDpi != density) recreate();
    }

    @Override
    protected void onPalette(Palette p) {
        root.setBackgroundColor(p.background);
        bars(p);
        strip.palette(p);
        dock.palette(p);
        deck.theme(p);
        arrange();
        if (drawer != null) {
            boolean open = drawerOpen();
            drawer.closed();
            root.removeView(drawer);
            drawer = null;
            if (open) openDrawer();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        touchedAt = Core.elapsed();
        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        touchedAt = Core.elapsed();
        return super.dispatchKeyEvent(event);
    }

    /** See WidgetHost. */
    boolean untouchedSince(long elapsed) {
        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        return touchedAt <= elapsed && !isChangingConfigurations() && !isFinishing()
                && (power == null || power.isInteractive());
    }

    /** For a widget with a window of another app above it; see WidgetHost. */
    void keepBars(boolean on) {
        if (keepBars == on) return;
        keepBars = on;
        bars(palette());
    }

    /** For widgets that need a permission. */
    void ask(String... wanted) {
        permissions.ask(this, ASK_WIDGET, wanted);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] wanted, int[] results) {
        super.onRequestPermissionsResult(code, wanted, results);
        permissions.answered(this, palette(), wanted, results);
        core().position().permissionChanged();
        deck.showAgain();
    }

    /** For a widget that needs the consent of another app; see WidgetHost. */
    boolean startAndReturn(Intent intent) {
        return Launch.forResult(this, intent, ASK_APP);
    }

    /** The widget asks the other app again, so the answer itself does not matter. */
    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == ASK_APP) deck.showAgain();
    }

    private void afterFirstFrame() {
        ViewTreeObserver.OnDrawListener[] listener = new ViewTreeObserver.OnDrawListener[1];
        listener[0] = () -> {
            if (framed) return;
            framed = true;
            // Runs after this frame; the listener must not be removed while it is being called.
            afterFrame = core().exec().main(() -> {
                root.getViewTreeObserver().removeOnDrawListener(listener[0]);
                if (started) startServices();
                deck.ready();
                offerFirstRun();
            });
        };
        root.getViewTreeObserver().addOnDrawListener(listener[0]);
    }

    /** Everything that the first frame can do without. */
    private void startServices() {
        apps.cancel();
        apps = repo.listen(this::appsChanged);
        repo.start();
        connections.start();
        appsChanged();
        if (!core().safeMode()) core().registry().homeShown(this);
    }

    private void offerFirstRun() {
        if (!started || firstRunOffered || core().safeMode()) return;
        firstRunOffered = true;
        if (!core().settings().get(HomeKeys.FIRST_RUN_DONE)) startActivity(new Intent(this, FirstRunActivity.class));
    }

    private void arrange() {
        View notice = null;
        if (core().safeMode()) {
            notice = SafeModeCard.create(this, palette(), this::restart);
        } else {
            deck.sync(palette());
            if (deck.isEmpty()) {
                notice = Ui.message(this, palette(), getString(R.string.home_no_widgets),
                        getString(R.string.home_choose_widgets), () -> SettingsActivity.open(this, WidgetsSection.ID));
            }
        }
        pane.arrange(core().settings().get(HomeKeys.DRIVER_SIDE) == HomeKeys.Side.RIGHT, notice);
    }

    private void appsChanged() {
        dock.apps(Favourites.current(core().settings(), repo.apps()));
        if (drawerOpen()) drawer.fill();
    }

    private void showStatus() {
        strip.status(core().status(), connections);
    }

    @Override
    protected void onMinute() {
        strip.tick();
        deck.check();
    }

    private boolean drawerOpen() {
        return drawer != null && drawer.getVisibility() == View.VISIBLE;
    }

    private void openDrawer() {
        if (drawerOpen()) return;
        if (drawer == null) {
            drawer = new DrawerView(this, core(), palette(), new DrawerActions());
            root.addView(drawer);
        }
        deck.covered(true);
        pane.setVisibility(View.GONE);
        drawer.setVisibility(View.VISIBLE);
        drawer.opened();
        drawer.setAlpha(0);
        drawer.animate().alpha(1).setDuration(120);
    }

    private void closeDrawer() {
        if (!drawerOpen()) return;
        drawer.closed();
        drawer.setVisibility(View.GONE);
        pane.setVisibility(View.VISIBLE);
        deck.covered(false);
    }

    /** Ends safe mode. Android starts the home screen again by itself, in a new process. */
    private void restart() {
        Process.killProcess(Process.myPid());
    }

    @SuppressWarnings("deprecation")
    private void bars(Palette p) {
        Window w = getWindow();
        w.setStatusBarColor(p.background);
        w.setNavigationBarColor(p.background);
        View v = w.getDecorView();
        int light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        v.setSystemUiVisibility((keepBars ? 0 : NO_BARS) | (p.night ? 0 : light));
    }

    private final class DockActions implements DockView.Actions {
        @Override
        public void openDrawer() {
            HomeActivity.this.openDrawer();
        }

        @Override
        public void openSettings() {
            SettingsActivity.open(HomeActivity.this, null);
        }

        @Override
        public void open(AppEntry app) {
            menu.open(app);
        }

        @Override
        public void menu(AppEntry app) {
            menu.show(app, true);
        }
    }

    private final class DrawerActions implements DrawerView.Actions {
        @Override
        public void open(AppEntry app) {
            menu.open(app);
        }

        @Override
        public void menu(AppEntry app) {
            menu.show(app, false);
        }

        @Override
        public void close() {
            closeDrawer();
        }
    }
}
