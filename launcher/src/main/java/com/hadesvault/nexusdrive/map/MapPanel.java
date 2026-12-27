package com.hadesvault.nexusdrive.map;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.Guard;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.WidgetState;

/** The map with its buttons and messages. Used by the widget and by the full screen map. */
@SuppressLint("ViewConstructor")
final class MapPanel extends FrameLayout implements PositionSource.Listener {
    private static final long RECENTRE_MS = 15000;

    /** What differs between the widget and the full screen. */
    interface Owner {
        /** Leads to the map settings. */
        void setup();

        void askLocation();

        /** A tap on the map; may do nothing. */
        void tap();

        /** Leaves the full screen, or null in the widget. */
        Runnable back();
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
    private LayoutParams centrePlace;
    private View zoomIn;
    private View zoomOut;
    private ImageView orientation;
    private Cancel storeListener = Cancel.NONE;
    private Cancel transferListener = Cancel.NONE;
    private Cancel orientationListener = Cancel.NONE;
    private Cancel positionListener = Cancel.NONE;
    private Cancel recentre = Cancel.NONE;
    private PositionSource.State position = PositionSource.State.SEARCHING;
    private String messageText = "";
    private boolean visible;

    /** @param guard gets the faults of everything that calls this panel directly */
    MapPanel(Context context, Core core, Palette palette, Owner owner, Guard guard) {
        super(context);
        this.core = core;
        this.owner = owner;
        this.guard = guard;
        this.palette = palette;
        store = MapStore.get(core);
        map = new MapView(context, store, palette, owner.back() != null, this::touched);
        if (owner.back() == null) map.setOnClickListener(v -> owner.tap());
        restoreView();
        build();
    }

    private void build() {
        removeAllViews();
        message = null;
        messageText = "";
        addView(map, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        Context c = getContext();
        LinearLayout right = column();
        zoomIn = button(R.drawable.map_plus, R.string.map_zoom_in, () -> zoom(1));
        zoomOut = button(R.drawable.map_minus, R.string.map_zoom_out, () -> zoom(-1));
        right.addView(zoomIn, cell());
        right.addView(zoomOut, cell());
        right.addView(button(R.drawable.map_navigate, R.string.map_navigate, this::navigate), cell());
        addView(right, place(Gravity.END | Gravity.BOTTOM));

        centre = button(R.drawable.map_centre, R.string.map_centre, this::centre);
        LayoutParams low = place(Gravity.START | Gravity.BOTTOM);
        low.width = Ui.dp(c, Ui.TOUCH);
        low.height = low.width;
        low.bottomMargin = aboveCredit();
        centrePlace = low;
        addView(centre, low);

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        orientation = null;
        if (owner.back() != null) {
            top.addView(button(R.drawable.map_back, R.string.map_back, owner.back()), cell());
            orientation = button(R.drawable.map_heading, R.string.map_heading_up, this::turn);
            top.addView(orientation, cell());
        }
        chip = Ui.text(c, palette.text, Ui.TEXT_MIN);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setMaxLines(2);
        int pad = Ui.dp(c, Ui.GAP);
        chip.setPadding(pad, 0, pad, 0);
        chip.setBackground(Ui.touchArea(c, palette.surface, palette.text));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.setMargins(pad / 2, pad / 2, pad / 2, pad / 2);
        top.addView(chip, lp);
        addView(top, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
        orientationChanged();
        update();
    }

    private int aboveCredit() {
        return Math.max(Ui.dp(getContext(), 40), (int) Math.ceil(map.creditHeight()));
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(getContext());
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LayoutParams place(int gravity) {
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, gravity);
        int m = Ui.dp(getContext(), Ui.GAP / 2f);
        lp.setMargins(m, m, m, m);
        return lp;
    }

    private LinearLayout.LayoutParams cell() {
        int size = Ui.dp(getContext(), Ui.TOUCH);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        int m = Ui.dp(getContext(), 3);
        lp.setMargins(m, m, m, m);
        return lp;
    }

    private ImageView button(int icon, int label, Runnable tap) {
        ImageView v = Ui.iconButton(getContext(), palette, icon, getContext().getString(label), tap);
        v.setBackground(Ui.touchArea(getContext(), palette.surface, palette.text));
        return v;
    }

    void show() {
        if (visible) return;
        visible = true;
        storeListener = store.listen(guard.guard(this::update));
        transferListener = store.transfer.listen(guard.guard(this::update));
        orientationListener = core.settings().listen(MapKeys.ORIENTATION, guard.guard(this::orientationChanged));
        store.acquire(user(), map::invalidate);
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
        recentre.cancel();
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
        if (core.settings().get(MapKeys.SOURCE) == MapKeys.Source.NONE) {
            return WidgetState.of(WidgetState.Status.NEEDS_SETUP, "no_map");
        }
        if (store.state() == MapStore.State.FAILED) return WidgetState.of(WidgetState.Status.ERROR, store.fault());
        if (store.state() != MapStore.State.READY) return WidgetState.of(WidgetState.Status.WAITING, "opening");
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
        map.camera.fix(fix);
        map.invalidate();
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

    /** Makes messages and buttons fit the present state. */
    private void update() {
        String sentence = sentence();
        boolean ok = sentence == null;
        if (!ok && !sentence.equals(messageText)) {
            if (message != null) removeView(message);
            message = Ui.message(getContext(), palette, sentence, getContext().getString(R.string.map_set_up), owner::setup);
            message.setBackgroundColor(palette.surface);
            message.setClickable(true);
            int below = owner.back() == null ? 0 : Ui.dp(getContext(), Ui.TOUCH + Ui.GAP);
            LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
            lp.topMargin = below;
            addView(message, lp);
        } else if (ok && message != null) {
            removeView(message);
            message = null;
        }
        messageText = ok ? "" : sentence;
        // Behind a message nothing has to be drawn.
        map.setVisibility(ok ? VISIBLE : INVISIBLE);
        if (ok && store.header() != null && !map.camera.hasCar && nothingSeen()) startView(store.header());
        boolean tall = getHeight() >= Ui.dp(getContext(), 3 * (Ui.TOUCH + 6) + 2 * Ui.GAP);
        zoomIn.setVisibility(tall ? VISIBLE : GONE);
        zoomOut.setVisibility(tall ? VISIBLE : GONE);
        centre.setVisibility(ok && map.camera.hasCar && !map.camera.following ? VISIBLE : GONE);
        if (centrePlace.bottomMargin != aboveCredit()) {
            centrePlace.bottomMargin = aboveCredit();
            centre.setLayoutParams(centrePlace);
        }
        chip();
        map.invalidate();
    }

    private String sentence() {
        Context c = getContext();
        boolean none = core.settings().get(MapKeys.SOURCE) == MapKeys.Source.NONE;
        if (none && store.transfer.running()) {
            int p = store.transfer.percent();
            return p < 0 ? c.getString(R.string.map_loading) : c.getString(R.string.map_loading_percent, p);
        }
        if (none) return c.getString(R.string.map_none);
        if (store.state() == MapStore.State.FAILED) return c.getString(MapTexts.open(store.fault()));
        return null;
    }

    private void chip() {
        int line = 0;
        Runnable tap = null;
        switch (position) {
            case NO_RECEIVER:
                line = R.string.map_no_gps;
                break;
            case NO_PERMISSION:
                line = R.string.map_no_permission;
                tap = owner::askLocation;
                break;
            case SWITCHED_OFF:
                line = R.string.map_location_off;
                tap = () -> Launch.start(getContext(), new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                break;
            case SEARCHING:
                line = R.string.map_searching;
                break;
            default:
                break;
        }
        chip.setVisibility(line == 0 || message != null ? GONE : VISIBLE);
        if (line != 0) chip.setText(line);
        chip.setMinHeight(Ui.dp(getContext(), tap == null ? 36 : Ui.TOUCH));
        Runnable action = tap;
        chip.setOnClickListener(tap == null ? null : v -> action.run());
        chip.setClickable(tap != null);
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
            orientation.setContentDescription(getContext().getString(up ? R.string.map_heading_up : R.string.map_north_up));
        }
        map.invalidate();
    }

    /** Opens the chosen app, or whatever app answers to a place. No position is handed over. */
    private void navigate() {
        String app = core.settings().get(MapKeys.NAVIGATION_APP);
        if (!app.isEmpty() && Launch.app(getContext(), app, null)) return;
        if (app.isEmpty() && Launch.start(getContext(), new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))) return;
        owner.setup();
    }

    private boolean nothingSeen() {
        return map.camera.x == 0.5 && map.camera.y == 0.5;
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
