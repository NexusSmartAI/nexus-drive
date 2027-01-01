/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.FreeWindow;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Reversing;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.info.PhoneApps;

import java.util.List;

/**
 * The home screen. The first frame holds clock and dock; widgets, apps and icons follow after it.
 * It hides the system bars to have room for all cards; a swipe from the edge shows them for a moment.
 */
public final class HomeActivity extends NexusActivity {
    private static final int ASK_WIDGET = 1;
    private static final int ASK_APP = 2;
    private static final long WELCOME_LATER_MS = 2000;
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
    private Cancel second = Cancel.NONE;
    private Cancel welcome = Cancel.NONE;
    /** Only PlainPage is there: none of the views and parts above. */
    private boolean plain;
    private boolean framed;
    private boolean started;
    private boolean keepBars;
    private int density;
    private long touchedAt = -1;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // Android keeps a home screen opened by its icon apart from the one of the home key. One is enough.
        if (newest != null && newest != this) {
            // The welcome page may still be open above the old one. SetUpChain knows how far it has come.
            newest.finishAndRemoveTask();
        }
        newest = this;
        plain = core().plainStart();
        if (plain) {
            setContentView(PlainPage.create(this, () -> {
                core().tryAgain();
                restart();
            }));
            return;
        }
        // If the views below crash also in safe mode, the next start must not build them once more.
        if (core().safeMode()) core().safeModeBegins();
        HomeKeys.forgetOld(core().settings());
        density = getResources().getConfiguration().densityDpi;
        repo = AppRepo.get(core());
        menu = new AppMenu(this, core(), this::appsChanged);
        deck = new WidgetDeck(this, core());
        strip = new StripView(this, palette());
        dock = new DockView(this, core(), palette(), new DockActions());
        fillDock();
        pane = new HomePane(this, palette(), strip, dock, deck,
                id -> PageMemory.chosen(core().settings(), id, FreeWindow.bootCount(this), slept()));
        connections = new Connections(core(), this::showStatus);
        root = new FrameLayout(this);
        root.addView(pane);
        setContent(root);
        pane.ground(still());
        bars();
        afterFirstFrame();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (plain) return;
        started = true;
        arrange();
        pane.page(PageMemory.now(core().settings(), FreeWindow.bootCount(this), slept()));
        tick();
        pane.started(true);
        deck.started(true);
        lights = core().status().listen(this::showStatus);
        core().work().shown(true, Core.elapsed());
        if (framed) {
            startServices();
            offerWelcome();
        }
    }

    @Override
    protected void onStop() {
        if (plain) {
            super.onStop();
            return;
        }
        started = false;
        second.cancel();
        welcome.cancel();
        pane.started(false);
        deck.started(false);
        apps.cancel();
        lights.cancel();
        connections.stop();
        core().registry().homeHidden(this);
        core().work().shown(false, Core.elapsed());
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        afterFrame.cancel();
        Sheet.closeAll(this);
        if (drawer != null) drawer.closed();
        if (deck != null) deck.destroy();
        if (newest == this) newest = null;
        super.onDestroy();
    }

    /** The app list is made again when it is opened the next time. */
    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (plain) return;
        pane.trim(level);
        if (level < TRIM_MEMORY_BACKGROUND && level != TRIM_MEMORY_RUNNING_CRITICAL) return;
        // Behind another app nobody sees the list, but the picture behind it is as large as the screen.
        if (!started) closeDrawer();
        if (drawer == null || drawerOpen()) return;
        root.removeView(drawer);
        drawer = null;
    }

    /** A dialog or the keyboard may have brought the bars back. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !plain) bars();
    }

    /** The home key was pressed while home is already in front. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (plain) return;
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
        if (plain) return;
        // Sizes in the views depend on the density. A new size or rotation needs only a new layout.
        if (now.densityDpi != density) recreate();
    }

    @Override
    protected void onPalette(Palette p) {
        if (plain) return;
        background(p);
        strip.palette(p);
        dock.palette(p);
        pane.palette(p);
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
        if (!plain) core().registry().homeKey(event);
        // Home uses no key of the steering wheel. What nobody here takes, Android hands on to the app that plays.
        return super.dispatchKeyEvent(event);
    }

    /** See WidgetHost. */
    boolean untouchedSince(long elapsed) {
        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        return touchedAt <= elapsed && !isChangingConfigurations() && !isFinishing()
                && (power == null || power.isInteractive());
    }

    /** See HomePane. */
    void stillChanged(WidgetCard card) {
        pane.stillChanged(card);
    }

    /** For a widget with a window of another app above it; see WidgetHost. */
    void keepBars(boolean on) {
        if (keepBars == on) return;
        keepBars = on;
        bars();
    }

    /** See WidgetHost. */
    boolean keepsPlace() {
        return pane.windowFits();
    }

    /** For widgets that need a permission. */
    void ask(String... wanted) {
        permissions.ask(this, ASK_WIDGET, wanted);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] wanted, int[] results) {
        super.onRequestPermissionsResult(code, wanted, results);
        if (plain) return;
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
        if (code == ASK_APP && !plain) deck.showAgain();
    }

    private void afterFirstFrame() {
        root.getViewTreeObserver().addOnDrawListener(() -> {
            // It stays, to count the pictures.
            core().work().frame();
            if (framed) return;
            framed = true;
            long now = Core.elapsed();
            core().work().first(now - Process.getStartElapsedRealtime(), now - core().born());
            // Runs after this frame.
            afterFrame = core().exec().main(() -> {
                if (started) startServices();
                deck.ready();
                offerWelcome();
                if (core().safeMode()) core().safeModeSeen();
            });
        });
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

    /** The welcome page: once by itself, and again only to go on after its tap. Nothing comes up over a reversing view. */
    private void offerWelcome() {
        welcome.cancel();
        if (!started || core().safeMode()) return;
        if (Reversing.now() == Reversing.State.YES) {
            welcome = core().exec().later(WELCOME_LATER_MS, this::offerWelcome);
            return;
        }
        if (SetUp.chain(core()).offer(SetUp.missing(this), HomeApps.isDefault(this))) {
            startActivity(new Intent(this, FirstRunActivity.class));
        } else {
            SetUp.tellRadar(core());
        }
    }

    /** How long the player has slept since it was started. */
    private static long slept() {
        return SystemClock.elapsedRealtime() - SystemClock.uptimeMillis();
    }

    private void arrange() {
        View notice = null;
        if (core().safeMode()) {
            notice = SafeModeCard.create(this, palette(), this::restart);
        } else {
            deck.sync(palette());
        }
        pane.arrange(HomeKeys.driverRight(core().settings().get(HomeKeys.DRIVER_SIDE),
                core().settings().get(CoreKeys.TRAFFIC)), View360.installed(this), notice);
    }

    private void appsChanged() {
        fillDock();
        if (drawerOpen()) drawer.fill();
    }

    /** Until the apps have been read, the dock is as it was the last time. */
    private void fillDock() {
        if (repo.state() != AppRepo.State.READY) {
            dock.apps(DockMemory.read(core().settings()), DockMemory.phone(core().settings()), true);
            return;
        }
        List<AppEntry> now = Favourites.current(core().settings(), repo.apps());
        AppEntry phone = PhoneKey.app(repo.apps(), now, PhoneApps.chosen(core().settings()), PhoneApps.known());
        DockMemory.keep(core().settings(), now, phone);
        dock.apps(now, phone, false);
    }

    private void showStatus() {
        strip.status(core().status(), connections);
    }

    /** The clock. Runs only while it can be seen, and asks the time again for each second, so it never drifts. */
    private void tick() {
        second.cancel();
        second = Cancel.NONE;
        if (!started || drawerOpen()) return;
        long now = System.currentTimeMillis();
        if (strip.tick(now)) deck.check();
        second = core().exec().later(ClockText.pause(now), this::tick);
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
        // The menu stays beside it. Asked each time, because the screen may have been turned.
        Rect beside = pane.besideDock();
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        lp.setMargins(beside.left, beside.top, beside.right, beside.bottom);
        drawer.setLayoutParams(lp);
        deck.covered(true);
        pane.drawer(true);
        drawer.setVisibility(View.VISIBLE);
        drawer.opened(pane.menuTile());
        drawer.setAlpha(0);
        drawer.animate().alpha(1).setDuration(120);
        second.cancel();
    }

    private void closeDrawer() {
        if (!drawerOpen()) return;
        drawer.closed();
        drawer.setVisibility(View.GONE);
        pane.drawer(false);
        deck.covered(false);
        tick();
    }

    /** Ends safe mode. Android starts the home screen again by itself, in a new process. */
    private void restart() {
        Process.killProcess(Process.myPid());
    }

    @SuppressWarnings("deprecation")
    private void bars() {
        getWindow().getDecorView().setSystemUiVisibility(keepBars ? 0 : NO_BARS);
    }

    private final class DockActions implements DockView.Actions {
        @Override
        public void openDrawer() {
            if (drawerOpen()) closeDrawer();
            else HomeActivity.this.openDrawer();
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
            // The menu changes the dock, and for that the real apps must be known.
            if (repo.state() == AppRepo.State.READY) menu.show(app, true);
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
