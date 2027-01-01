/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.Guard;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.MapKeySide;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.WidgetState;

/** The map with its buttons and messages. Used by the widget and by the full screen map. */
@SuppressLint("ViewConstructor")
final class MapPanel extends FrameLayout implements PositionSource.Listener {
    private static final long RECENTRE_MS = 15000;
    /** A piece of the online map needs some seconds; only after that the map says that something is missing. */
    private static final long NO_PICTURE_MS = 4000;
    /** The same page as in the settings of the map. */
    private static final String COPYRIGHT_PAGE = "https://www.openstreetmap.org/copyright";

    private enum Ask { SET_UP, ALLOW, ZOOM_IN }

    /** What differs between the widget and the full screen. */
    interface Owner {
        /** Leads to the map settings. */
        void setup();

        void askLocation();

        /** A tap on the map; may do nothing. */
        void tap();

        /**
         * Opens a navigation app after a tap.
         *
         * @return false when Android could not start it
         */
        boolean openApp(Intent intent);

        /** Leaves the full screen, or null in the widget. */
        Runnable back();

        /** The screen with this map has the focus again, for example because the window of another app was closed. */
        default void focused() {
        }
    }

    private final Core core;
    private final MapStore store;
    private final Owner owner;
    private final Guard guard;
    private final MapView map;
    private Palette palette;
    private View message;
    private TextView chip;
    private View centre;
    private View zoomIn;
    private View zoomOut;
    private ImageView orientation;
    private Cancel storeListener = Cancel.NONE;
    private Cancel transferListener = Cancel.NONE;
    private Cancel orientationListener = Cancel.NONE;
    private Cancel positionListener = Cancel.NONE;
    private Cancel recentre = Cancel.NONE;
    private Cancel networkListener = Cancel.NONE;
    private Cancel onlineListener = Cancel.NONE;
    private Cancel noPictureSoon = Cancel.NONE;
    private PositionSource.State position = PositionSource.State.SEARCHING;
    private String messageText = "";
    private boolean visible;
    private boolean googleMaps;
    private int toldPercent = -2;
    private boolean noPicture;
    /** What the action of the present message does. */
    private Ask asks = Ask.SET_UP;
    private View navigation;
    private TextView name;
    private LinearLayout top;
    /** Lies over the line about the source, which is too low for a finger. */
    private View credit;

    /** @param guard gets the faults of everything that calls this panel directly */
    MapPanel(Context context, Core core, Palette palette, Owner owner, Guard guard) {
        super(context);
        this.core = core;
        this.owner = owner;
        this.guard = guard;
        this.palette = palette;
        store = MapStore.get(core);
        map = new MapView(context, store, palette, owner.back() != null, new MapView.Listener() {
            @Override
            public void onTouch(boolean down) {
                touched(down);
            }

            @Override
            public void onPicture(boolean there) {
                guard.guard(() -> picture(there)).run();
            }
        });
        if (owner.back() == null) map.setOnClickListener(v -> owner.tap());
        googleMaps = offersGoogleMaps();
        restoreView();
        build();
    }

    private void build() {
        removeAllViews();
        message = null;
        messageText = "";
        addView(map, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        Context c = getContext();
        credit = new View(c);
        credit.setBackground(Ui.touchArea(c, 0, palette.text, Ui.KEY_RADIUS));
        credit.setContentDescription(c.getString(R.string.map_credit_open));
        credit.setOnClickListener(v -> openCredit());
        addView(credit, new LayoutParams(0, 0));
        zoomIn = key(R.drawable.map_plus, R.string.map_zoom_in, () -> zoom(1));
        zoomOut = key(R.drawable.map_minus, R.string.map_zoom_out, () -> zoom(-1));
        navigation = navigationKey(c);
        centre = key(R.drawable.map_centre, R.string.map_centre, this::centre);
        for (View v : new View[]{zoomIn, zoomOut, navigation, centre}) addView(v, new LayoutParams(0, 0));

        top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        orientation = null;
        int size = Ui.dp(c, Ui.TOUCH);
        LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(size, size);
        cell.rightMargin = Ui.dp(c, KeyPlan.GAP);
        if (owner.back() != null) {
            top.addView(key(R.drawable.map_back, R.string.map_back, owner.back()), cell);
            orientation = key(R.drawable.map_heading, R.string.map_heading_up, this::turn);
            top.addView(orientation, cell);
        }
        chip = Ui.text(c, palette.text, Ui.TEXT_MIN);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setMaxLines(2);
        int pad = Ui.dp(c, Ui.GAP);
        chip.setPadding(pad, 0, pad, 0);
        top.addView(chip, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        addView(top, new LayoutParams(0, 0));
        orientationChanged();
        update();
    }

    /** Our own sign, and on a large map the name of the app beside it. The voice says the name in any case. */
    private View navigationKey(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setGravity(Gravity.CENTER);
        v.setBackground(Ui.key(c, palette, palette.mapKey0, palette.mapKey1, Ui.KEY_RADIUS));
        v.setContentDescription(c.getString(googleMaps ? R.string.map_google_about : R.string.map_navigate));
        v.setOnClickListener(x -> navigate());
        v.addView(Ui.sign(c, googleMaps ? R.drawable.map_open : R.drawable.map_navigate, palette.text, googleMaps ? 30 : 34, null));
        name = Ui.text(c, palette.text, 19);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setText(R.string.map_google);
        name.setMaxLines(1);
        name.setPadding(Ui.dp(c, 8), 0, 0, 0);
        name.setVisibility(GONE);
        v.addView(name);
        return v;
    }

    private ImageView key(int icon, int label, Runnable tap) {
        ImageView v = Ui.iconButton(getContext(), palette, icon, getContext().getString(label), tap);
        v.setBackground(Ui.key(getContext(), palette, palette.mapKey0, palette.mapKey1, Ui.KEY_RADIUS));
        return v;
    }

    /** Puts everything that lies on the map at its place for the present size. */
    private void arrange(boolean ok) {
        Context c = getContext();
        float dp = getResources().getDisplayMetrics().density;
        boolean left = keysLeft();
        KeyPlan k = new KeyPlan((int) (getWidth() / dp), (int) (getHeight() / dp), left);
        see(zoomIn, ok && k.zoom);
        see(zoomOut, ok && k.zoom);
        see(credit, ok);
        int side = left ? Gravity.LEFT : Gravity.RIGHT;
        int other = left ? Gravity.RIGHT : Gravity.LEFT;
        place(zoomIn, side | Gravity.TOP, k.plusSide, KeyPlan.EDGE);
        place(zoomOut, side | Gravity.TOP, k.minusSide, k.minusTop);
        see(name, k.wide && googleMaps);
        int across = k.wide && googleMaps ? KeyPlan.WIDE : KeyPlan.KEY;
        place(navigation, side | Gravity.BOTTOM, KeyPlan.EDGE, KeyPlan.EDGE, Ui.dp(c, across), Ui.dp(c, KeyPlan.KEY));
        map.setButtons(Ui.dp(c, across + 2 * KeyPlan.EDGE), left);
        // On the full screen a finger moves the map, and no plate lies over it.
        if (owner.back() == null) map.setMiddle(k.carX(getWidth() / dp) * dp, k.lowest * dp);
        int lines = Math.max(Ui.dp(c, Ui.TOUCH), (int) Math.ceil(map.creditHeight()));
        place(credit, other | Gravity.BOTTOM, 0, 0, (int) map.creditWidth() + Ui.dp(c, 2 * 6), lines);
        place(centre, other | Gravity.BOTTOM, KeyPlan.EDGE, Math.round(lines / dp));
        int room = getWidth() - Ui.dp(c, 2 * KeyPlan.EDGE + (ok ? k.taken : 0));
        chip.setMaxWidth(Math.max(1, room - (owner.back() == null ? 0 : 2 * Ui.dp(c, KeyPlan.KEY + KeyPlan.GAP))));
        place(top, other | Gravity.TOP, KeyPlan.EDGE, KeyPlan.EDGE, LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    private boolean keysLeft() {
        if (owner.back() != null || getWidth() <= 0) return false;
        int[] at = new int[2];
        getLocationInWindow(at);
        return MapKeySide.left(at[0], getWidth(), getRootView().getWidth());
    }

    private void place(View v, int gravity, int fromSide, int fromEnd) {
        int size = Ui.dp(getContext(), KeyPlan.KEY);
        place(v, gravity, fromSide, fromEnd, size, size);
    }

    /** Changes only what is different, because a change asks for another layout. @param fromSide in dp, as fromEnd */
    private void place(View v, int gravity, int fromSide, int fromEnd, int w, int h) {
        int x = Ui.dp(getContext(), fromSide);
        int y = Ui.dp(getContext(), fromEnd);
        LayoutParams lp = (LayoutParams) v.getLayoutParams();
        if (lp.gravity == gravity && lp.width == w && lp.height == h && lp.leftMargin == x && lp.topMargin == y) return;
        lp = new LayoutParams(w, h, gravity);
        lp.setMargins(x, y, x, y);
        v.setLayoutParams(lp);
    }

    private static void see(View v, boolean on) {
        int wanted = on ? VISIBLE : GONE;
        if (v.getVisibility() != wanted) v.setVisibility(wanted);
    }

    private void openCredit() {
        if (Launch.start(getContext(), new Intent(Intent.ACTION_VIEW, Uri.parse(COPYRIGHT_PAGE)))) return;
        Toast.makeText(getContext(), COPYRIGHT_PAGE, Toast.LENGTH_LONG).show();
    }

    /** An app that the user has chosen in the settings comes before Google Maps. */
    private boolean offersGoogleMaps() {
        return core.settings().get(MapKeys.NAVIGATION_APP).isEmpty()
                && getContext().getPackageManager().getLaunchIntentForPackage(Navigation.GOOGLE_MAPS) != null;
    }

    void show() {
        if (visible) return;
        visible = true;
        if (googleMaps != offersGoogleMaps()) {
            googleMaps = !googleMaps;
            build();
        }
        storeListener = store.listen(guard.guard(this::update));
        transferListener = store.transfer.listen(guard.guard(() -> {
            // Once a second it tells its bytes; here only whole percent are shown.
            int now = store.transfer.running() ? store.transfer.percent() : -2;
            if (now == toldPercent) return;
            toldPercent = now;
            update();
        }));
        orientationListener = core.settings().listen(MapKeys.ORIENTATION, guard.guard(this::orientationChanged));
        store.acquire(user(), map::invalidate);
        networkListener = core.internet().listen(came -> {
            if (came) store.online.tiles.networkCame();
        });
        onlineListener = core.settings().listen(MapKeys.ONLINE, guard.guard(this::onlineChanged));
        // The first answers come at once; when one of them failed, this panel has been hidden already.
        if (!visible) return;
        Fix last = core.position().last();
        if (last != null) map.camera.fix(last);
        map.setActive(true);
        orientationChanged();
        Cancel listening = core.position().listen(guard.guard(this));
        if (!visible) {
            listening.cancel();
            return;
        }
        positionListener = listening;
        // The pause before "no map here" has ended with the last hide().
        if (!map.hasPicture()) picture(false);
        update();
    }

    /** The store compares the wishes with this object. */
    private Object user() {
        return map;
    }

    void hide() {
        if (!visible) return;
        visible = false;
        positionListener.cancel();
        storeListener.cancel();
        transferListener.cancel();
        orientationListener.cancel();
        networkListener.cancel();
        onlineListener.cancel();
        recentre.cancel();
        noPictureSoon.cancel();
        noPictureSoon = Cancel.NONE;
        map.setActive(false);
        map.camera.recentre();
        store.release(user());
        saveView();
    }

    void theme(Palette p) {
        palette = p;
        map.theme(p);
        build();
    }

    WidgetState state() {
        if (store.state() == MapStore.State.FAILED) return WidgetState.of(WidgetState.Status.ERROR, store.fault());
        if (store.state() == MapStore.State.OPENING) return WidgetState.of(WidgetState.Status.WAITING, "opening");
        if (noPicture) return WidgetState.of(WidgetState.Status.WAITING, "no_picture");
        switch (position) {
            case NO_RECEIVER:
                return WidgetState.of(WidgetState.Status.ERROR, "no_gps");
            case NO_PERMISSION:
                return WidgetState.of(WidgetState.Status.NEEDS_SETUP, "no_permission");
            case SWITCHED_OFF:
                return WidgetState.of(WidgetState.Status.NEEDS_SETUP, "location_off");
            case SEARCHING:
                return WidgetState.of(WidgetState.Status.WAITING, "no_fix");
            default:
                return WidgetState.ok();
        }
    }

    @Override
    public void onFix(Fix fix) {
        boolean first = !map.isPlaceKnown();
        map.camera.fix(fix);
        // The message that waits for a place goes away.
        if (first) update();
        else map.invalidate();
    }

    @Override
    public void onState(PositionSource.State state) {
        position = state;
        map.setStale(state != PositionSource.State.FIXED);
        update();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        // A change of visibility during layout would be lost.
        post(guard.guard(this::update));
    }

    /** On the home screen the map paints its whole card. */
    @Override
    public boolean isOpaque() {
        // Android may ask before the constructor has ended.
        return owner != null && owner.back() == null || super.isOpaque();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) guard.guard(owner::focused).run();
    }

    /** Makes messages and buttons fit the present state. */
    private void update() {
        String sentence = sentence();
        boolean ok = sentence == null;
        Ask ask = tooFar() ? Ask.ZOOM_IN : position == PositionSource.State.NO_PERMISSION ? Ask.ALLOW : Ask.SET_UP;
        if (!ok && (!sentence.equals(messageText) || ask != asks)) {
            if (message != null) removeView(message);
            asks = ask;
            message = Ui.message(getContext(), palette, sentence, getContext().getString(ask == Ask.ZOOM_IN
                            ? R.string.map_zoom_in : ask == Ask.ALLOW ? R.string.map_allow : R.string.map_set_up),
                    ask == Ask.ZOOM_IN ? this::zoomToFile : ask == Ask.ALLOW ? owner::askLocation : owner::setup);
            LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
            lp.topMargin = owner.back() == null ? 0 : Ui.dp(getContext(), Ui.TOUCH + KeyPlan.EDGE);
            // The way to the navigation app stays, at the lower edge.
            lp.bottomMargin = Ui.dp(getContext(), KeyPlan.KEY + KeyPlan.EDGE);
            addView(message, 1, lp);
        } else if (ok && message != null) {
            removeView(message);
            message = null;
        }
        messageText = ok ? "" : sentence;
        map.setQuiet(!ok);
        if (ok && store.header() != null && !map.isPlaceKnown()) startView(store.header());
        // Also beside a message: the user may have moved the map to where there is none.
        centre.setVisibility((ok || noPicture) && map.camera.hasCar && !map.camera.following ? VISIBLE : GONE);
        arrange(ok);
        chip();
        map.invalidate();
    }

    /** What stands here instead of a map: while no place on earth is known, or while there is no map for the place. */
    private String sentence() {
        Context c = getContext();
        if (map.isPlaceKnown() && noPicture) {
            if (tooFar()) return c.getString(R.string.map_too_far);
            if (position == PositionSource.State.NO_PERMISSION) return c.getString(R.string.map_first_permission);
            if (store.transfer.running()) {
                int p = store.transfer.percent();
                return p < 0 ? c.getString(R.string.map_loading) : c.getString(R.string.map_loading_percent, p);
            }
            if (store.state() == MapStore.State.FAILED) return c.getString(MapTexts.open(store.fault()));
            return c.getString(core.settings().get(MapKeys.ONLINE) ? R.string.map_no_picture
                    : R.string.map_no_picture_off);
        }
        if (map.isPlaceKnown() || store.header() != null || store.state() == MapStore.State.OPENING) return null;
        switch (position) {
            case NO_RECEIVER:
                return c.getString(R.string.map_no_gps_no_map);
            case NO_PERMISSION:
                return c.getString(R.string.map_first_permission);
            case SWITCHED_OFF:
                return c.getString(R.string.map_first_location_off);
            default:
                return c.getString(R.string.map_first_searching);
        }
    }

    /** The map file has this place, but not so far out. */
    private boolean tooFar() {
        return noPicture && map.isPlaceKnown() && store.tooFar(map.camera);
    }

    /** At once: a view without a picture draws no further frames, so a smooth zoom would stop after the first one. */
    private void zoomToFile() {
        MapCamera c = map.camera;
        double levels = store.header() == null ? 1 : Math.max(1, store.header().minZoom + 1 - c.zoom);
        c.look(c.x, c.y, c.zoom + levels);
        map.invalidate();
    }

    private void picture(boolean there) {
        noPictureSoon.cancel();
        noPictureSoon = Cancel.NONE;
        if (there) {
            if (!noPicture) return;
            noPicture = false;
            update();
        } else if (visible) {
            noPictureSoon = core.exec().later(NO_PICTURE_MS, guard.guard(() -> {
                noPicture = true;
                update();
            }));
        }
    }

    private void onlineChanged() {
        store.online.tiles.again();
        update();
    }

    private void chip() {
        CharSequence line = null;
        Runnable tap = null;
        switch (position) {
            case NO_RECEIVER:
                line = text(R.string.map_no_gps);
                break;
            case NO_PERMISSION:
                line = text(R.string.map_no_permission);
                tap = owner::askLocation;
                break;
            case SWITCHED_OFF:
                line = text(R.string.map_location_off);
                tap = () -> Launch.start(getContext(), new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                break;
            case SEARCHING:
                line = text(R.string.map_searching);
                break;
            default:
                break;
        }
        if (tap == null && store.transfer.running()) {
            int p = store.transfer.percent();
            line = p < 0 ? text(R.string.map_loading) : getContext().getString(R.string.map_loading_percent, p);
        } else if (tap == null && store.state() == MapStore.State.FAILED) {
            line = text(MapTexts.open(store.fault()));
            tap = owner::setup;
        }
        chip.setVisibility(line == null || message != null ? GONE : VISIBLE);
        if (line != null) chip.setText(line);
        chip.setMinHeight(Ui.dp(getContext(), tap == null ? 36 : Ui.TOUCH));
        chip.setBackground(tap == null ? Ui.area(getContext(), Palette.part(palette.mapLand, 0.9f), 10)
                : Ui.key(getContext(), palette, palette.mapKey0, palette.mapKey1, Ui.KEY_RADIUS));
        Runnable action = tap;
        chip.setOnClickListener(tap == null ? null : v -> action.run());
        chip.setClickable(tap != null);
    }

    private CharSequence text(int res) {
        return getContext().getText(res);
    }

    private void touched(boolean down) {
        recentre.cancel();
        if (down) return;
        update();
        if (visible && !map.camera.following) recentre = core.exec().later(RECENTRE_MS, guard.guard(this::centre));
    }

    private void centre() {
        recentre.cancel();
        map.camera.recentre();
        update();
    }

    private void zoom(int levels) {
        map.camera.zoomBy(levels);
        map.invalidate();
    }

    private void turn() {
        boolean up = core.settings().get(MapKeys.ORIENTATION) == MapKeys.Orientation.HEADING_UP;
        core.settings().set(MapKeys.ORIENTATION, up ? MapKeys.Orientation.NORTH_UP : MapKeys.Orientation.HEADING_UP);
        if (!visible) orientationChanged();
    }

    private void orientationChanged() {
        boolean up = core.settings().get(MapKeys.ORIENTATION) == MapKeys.Orientation.HEADING_UP;
        map.camera.setHeadingUp(up);
        if (orientation != null) {
            orientation.setImageResource(up ? R.drawable.map_heading : R.drawable.map_north);
            orientation.setContentDescription(
                    getContext().getString(up ? R.string.map_heading_up : R.string.map_north_up));
        }
        map.invalidate();
    }

    /** Opens the chosen app, or Google Maps at this place, or whatever app answers to a place. */
    private void navigate() {
        ComponentName chosen = ComponentName.unflattenFromString(core.settings().get(MapKeys.NAVIGATION_APP));
        Intent intent;
        if (chosen != null) {
            intent = Navigation.app(chosen);
        } else if (googleMaps) {
            boolean known = map.isPlaceKnown();
            intent = Navigation.google(known, Mercator.latitude(map.camera.hasCar ? map.camera.carY : map.camera.y),
                    Mercator.longitude(map.camera.hasCar ? map.camera.carX : map.camera.x));
        } else {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(Navigation.NO_PLACE));
        }
        if (!owner.openApp(intent)) owner.setup();
    }

    private void startView(MapHeader h) {
        double latitude = h.hasStart ? h.startLatitude / 1e6 : (h.minLatitude + (double) h.maxLatitude) / 2e6;
        double longitude = h.hasStart ? h.startLongitude / 1e6 : (h.minLongitude + (double) h.maxLongitude) / 2e6;
        map.camera.look(Mercator.x(longitude), Mercator.y(latitude), 10);
    }

    private void restoreView() {
        long latitude = core.settings().get(MapKeys.LAST_LATITUDE);
        long longitude = core.settings().get(MapKeys.LAST_LONGITUDE);
        double zoom = core.settings().get(MapKeys.LAST_ZOOM) / 10.0;
        boolean known = latitude <= 90_000 && longitude <= 180_000;
        map.camera.look(known ? Mercator.x(longitude / 1e3) : 0.5, known ? Mercator.y(latitude / 1e3) : 0.5, zoom);
    }

    private void saveView() {
        core.settings().set(MapKeys.LAST_ZOOM, Math.round(map.camera.zoom * 10));
        if (!map.camera.hasCar) return;
        core.settings().set(MapKeys.LAST_LATITUDE, Math.round(Mercator.latitude(map.camera.carY) * 1e3));
        core.settings().set(MapKeys.LAST_LONGITUDE, Math.round(Mercator.longitude(map.camera.carX) * 1e3));
    }
}
