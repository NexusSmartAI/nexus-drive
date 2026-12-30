/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** Draws the tiles, names, the car and the credit line, and handles touch. Nothing is allocated while drawing. */
@SuppressLint("ViewConstructor")
final class MapView extends View {
    /** About 30 frames a second while something moves; none when the picture stands still. */
    /** 20 pictures each second on the full screen, 10 on the card: there the road moves only a few pixels each second. */
    private static final long FRAME_MS = 50;
    private static final int CARD_FRAME_MS = 100;
    private static final int PARENT_LEVELS = 4;
    /** On the home screen the card has little room; the full screen uses the normal smallest size. */
    private static final int CREDIT_SMALL_SP = 14;
    /** After this time the age of a saved online map is shown. */
    private static final long SHOW_AGE_DAYS = 8;

    interface Listener {
        /** The user has put a finger on the map or let go of it. */
        void onTouch(boolean down);

        /** There is a map to look at now, or none; see TilePlan.nothing(). Called when that changes, not while drawing. */
        void onPicture(boolean there);
    }

    final MapCamera camera = new MapCamera();
    private final MapStore store;
    private final Listener listener;
    private final TilePlan plan = new TilePlan();
    private final LabelPlacer placer = new LabelPlacer();
    private final Tile[] shown = new Tile[TilePlan.MAX_TILES];
    /** Missing tiles of the file, and missing or old ones of the online map. */
    private final long[] missing = new long[2 * TilePlan.MAX_TILES];
    /** One object for all frames: tells the store after the frame which tiles are missing. */
    private final Runnable wish = this::tellMissing;
    private int lacking;
    private boolean wishWaits;
    private boolean wished;
    private int blank;
    /** The tile under the middle of the camera, in most cases the place of the car; -1 for none. */
    private int middle;
    private boolean middleBlank;
    private boolean hasPicture = true;
    /** When the oldest visible piece that should be renewed was loaded; 0 when all are new. */
    private long oldest;
    private long ageDays;
    /** Room at the right edge for the buttons. The credit line stays beside them. */
    private int buttons;
    private final Rect source = new Rect();
    private final RectF target = new RectF();
    private final Paint picture = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint online = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final ColorMatrixColorFilter dark = new ColorMatrixColorFilter(MapColors.darkPicture());
    private final Paint flat = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint creditPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();
    /** Only the full screen map is moved by a finger. On the home screen a swipe turns the page, and the map stays at the car. */
    private final boolean moves;
    private final GestureDetector gestures;
    private final ScaleGestureDetector pinch;
    private final float unit;
    private final float gap;
    private final float halo;
    private Palette palette;
    private MapColors colors;
    private StaticLayout credit;
    private float creditWidth;
    private boolean active;
    private boolean stale = true;
    /** A sentence stands here instead of a map. */
    private boolean quiet;
    private double cos;
    private double sin;

    MapView(Context context, MapStore store, Palette palette, boolean fullScreen, Listener listener) {
        super(context);
        this.store = store;
        this.listener = listener;
        moves = fullScreen;
        unit = Ui.dp(context, 100) / 100f;
        gap = 6 * unit;
        halo = 3.5f * unit;
        creditPaint.setTextSize(Ui.sp(context, fullScreen ? Ui.TEXT_MIN : CREDIT_SMALL_SP));
        text.setTextAlign(Paint.Align.CENTER);
        text.setStrokeJoin(Paint.Join.ROUND);
        arrow.moveTo(0, -17 * unit);
        arrow.lineTo(12 * unit, 14 * unit);
        arrow.lineTo(0, 7 * unit);
        arrow.lineTo(-12 * unit, 14 * unit);
        arrow.close();
        gestures = new GestureDetector(context, new Touch());
        pinch = new ScaleGestureDetector(context, new Pinch());
        setContentDescription(context.getString(R.string.map_picture));
        theme(palette);
    }

    void theme(Palette p) {
        palette = p;
        colors = MapColors.of(p.night);
        creditPaint.setColor(colors.label);
        online.setColorFilter(p.night ? dark : null);
        invalidate();
    }

    void setActive(boolean on) {
        active = on;
        if (on) invalidate();
    }

    /**
     * Without any map for this place a calm area is better than an empty grey one with an arrow. The view still looks for
     * the pieces of the map with each new position, so that the map comes back by itself.
     */
    void setQuiet(boolean on) {
        if (quiet == on) return;
        quiet = on;
        invalidate();
    }

    /** The position is old: the car symbol turns grey. */
    void setStale(boolean old) {
        if (stale == old) return;
        stale = old;
        invalidate();
    }

    /** How wide the column of buttons at the right edge is, with its margins. */
    void setButtons(int width) {
        if (buttons == width) return;
        buttons = width;
        layoutCredit();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        layoutCredit();
    }

    private void layoutCredit() {
        int w = getWidth();
        if (w <= 0) return;
        String line = getResources().getString(R.string.map_credit);
        if (ageDays > 0) line += "\n" + getResources().getString(R.string.map_saved_age, ageDays);
        int room = Math.max(1, w - Math.round(3 * gap) - buttons);
        int width = Math.min(room, (int) Math.ceil(Layout.getDesiredWidth(line, creditPaint)) + 1);
        credit = StaticLayout.Builder.obtain(line, 0, line.length(), creditPaint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).build();
        creditWidth = 0;
        for (int i = 0; i < credit.getLineCount(); i++) creditWidth = Math.max(creditWidth, credit.getLineWidth(i));
    }

    private float anchorX() {
        return getWidth() / 2f;
    }

    /** With the driving direction up, more of the road ahead is shown than of the road behind. */
    private float anchorY() {
        return getHeight() * (camera.isHeadingUp() ? 0.66f : 0.5f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        boolean busy = camera.step(Core.elapsed());
        int w = getWidth();
        int h = getHeight();
        canvas.drawColor(quiet ? palette.surface : colors.outside);
        MapHeader header = store.header();
        if (header != null || store.onlineAllowed() && isPlaceKnown()) {
            double r = Math.toRadians(camera.bearing);
            cos = Math.cos(r);
            sin = Math.sin(r);
            plan.compute(camera, w, h, anchorX(), anchorY(), store.tilePixels, store.maxTiles, firstZoom(header),
                    colors.night);
            tiles(canvas);
            if (quiet) canvas.drawColor(palette.surface);
            else names(canvas, w, h);
        }
        if (quiet) return;
        car(canvas);
        credit(canvas, h);
        if (busy && active) postInvalidateDelayed(moves ? FRAME_MS : CARD_FRAME_MS);
    }

    /** Whether the last frame showed a map. */
    boolean hasPicture() {
        return hasPicture;
    }

    /** False before the first position ever: then there is nothing to show, and no server should be asked. */
    boolean isPlaceKnown() {
        return camera.hasCar || camera.x != 0.5 || camera.y != 0.5;
    }

    /** Far away from the levels of the file the online map takes over. */
    private int firstZoom(MapHeader header) {
        return header == null || Math.round(camera.zoom) < header.minZoom - 1 ? 0 : header.minZoom;
    }

    private void tiles(Canvas canvas) {
        double world = camera.world(store.tilePixels);
        double size = world / (1 << plan.zoom);
        long now = System.currentTimeMillis();
        lacking = 0;
        blank = 0;
        middle = plan.under(camera);
        middleBlank = false;
        oldest = 0;
        canvas.save();
        canvas.translate(anchorX(), anchorY());
        canvas.rotate((float) -camera.bearing);
        for (int i = 0; i < plan.count; i++) {
            long key = plan.keys[i];
            float left = (float) (TileKey.x(key) * size - camera.x * world);
            float top = (float) (TileKey.y(key) * size - camera.y * world);
            // Half a pixel more on each side, so that no gaps shine through on a turned map.
            target.set(left - 0.5f, top - 0.5f, (float) (left + size) + 0.5f, (float) (top + size) + 0.5f);
            shown[i] = null;
            tile(canvas, key, i, store.cover(key), now);
        }
        canvas.restore();
        // Starting work allocates memory, so it does not belong into the frame.
        boolean told = hasPicture == there() && ageDays == age(now);
        if (!wishWaits && (lacking > 0 || wished || !told)) wishWaits = post(wish);
    }

    /** The map file comes first. Where it has nothing or only a part, the online map helps. */
    private void tile(Canvas canvas, long key, int at, int cover, long now) {
        Tile own = cover == Cover.FULL ? store.tile(key) : null;
        boolean helped = cover != Cover.FULL || own != null && own.hole;
        int lift = Math.min(store.onlineLift, TileKey.zoom(key));
        long place = TileKey.online(TileKey.parent(key, lift));
        if (helped && TileKey.zoom(place) <= OnlineMap.MAX_ZOOM) {
            Tile found = store.tile(place);
            boolean old = found != null && found.old(now);
            if ((found == null || old) && store.onlineAllowed()) missing[lacking++] = place;
            if (found != null) {
                if (old && (oldest == 0 || found.loaded < oldest)) oldest = found.loaded;
                part(canvas, found.bitmap, key, lift, online);
                return;
            }
        }
        if (cover == Cover.PART) own = store.tile(key);
        if (own == null && cover != Cover.NONE) missing[lacking++] = key;
        if (own != null && !own.hole) {
            shown[at] = own;
            draw(canvas, own);
            return;
        }
        if (cover != Cover.NONE && own == null && coarse(canvas, key)) return;
        if (helped && coarse(canvas, TileKey.online(key))) return;
        // A place that is only waiting for the file will have a picture in a moment.
        if (!helped) return;
        blank++;
        if (at == middle) middleBlank = true;
    }

    private void draw(Canvas canvas, Tile tile) {
        if (tile.bitmap == null) {
            flat.setColor(tile.color);
            flat.setStyle(Paint.Style.FILL);
            canvas.drawRect(target, flat);
        } else {
            canvas.drawBitmap(tile.bitmap, null, target, picture);
        }
    }

    private boolean there() {
        return !TilePlan.nothing(blank, plan.count, middleBlank);
    }

    private long age(long now) {
        long days = oldest == 0 ? 0 : (now - oldest) / TileDisk.DAY_MS;
        return days >= SHOW_AGE_DAYS ? days : 0;
    }

    private void tellMissing() {
        wishWaits = false;
        wished = lacking > 0;
        store.want(this, missing, lacking);
        long days = age(System.currentTimeMillis());
        if (days != ageDays) {
            ageDays = days;
            layoutCredit();
            invalidate();
        }
        if (hasPicture == there()) return;
        hasPicture = there();
        listener.onPicture(hasPicture);
    }

    /** Until the tile is ready, shows the matching part of a coarser one. */
    private boolean coarse(Canvas canvas, long key) {
        for (int up = 1; up <= PARENT_LEVELS && up <= TileKey.zoom(key); up++) {
            Tile tile = store.tile(TileKey.parent(key, up));
            if (tile == null || tile.hole) continue;
            if (tile.bitmap == null) {
                draw(canvas, tile);
                return true;
            }
            part(canvas, tile.bitmap, key, up, tile.online ? online : picture);
            return true;
        }
        return false;
    }

    /** Draws the part of a picture, some levels further out, that belongs to this tile. */
    private void part(Canvas canvas, Bitmap bitmap, long key, int up, Paint paint) {
        int part = bitmap.getWidth() >> up;
        int x = (TileKey.x(key) & (1 << up) - 1) * part;
        int y = (TileKey.y(key) & (1 << up) - 1) * part;
        source.set(x, y, x + part, y + part);
        canvas.drawBitmap(bitmap, source, target, paint);
    }

    private void names(Canvas canvas, int w, int h) {
        double world = camera.world(store.tilePixels);
        placer.begin();
        if (credit != null) placer.place("", 0, h - credit.getHeight() - 3 * gap, creditWidth + 4 * gap, h);
        for (int rank = 0; rank < Label.RANKS; rank++) {
            for (int i = 0; i < plan.count; i++) {
                if (shown[i] == null) continue;
                for (Label l : shown[i].labels) {
                    if (l.rank() == rank) name(canvas, l, world, w, h);
                }
            }
        }
        for (int i = 0; i < plan.count; i++) shown[i] = null;
    }

    private void name(Canvas canvas, Label l, double world, int w, int h) {
        double dx = (l.x - camera.x) * world;
        double dy = (l.y - camera.y) * world;
        float x = anchorX() + (float) (dx * cos + dy * sin);
        float y = anchorY() + (float) (dy * cos - dx * sin);
        float half = l.width / 2;
        // A name that would be cut off by the edge is left out.
        if (x - half < 0 || x + half > w || y < 0 || y > h) return;
        float size = MapStore.labelSize(getContext(), l.kind);
        boolean dot = l.kind == Kind.FUEL || l.kind == Kind.HOSPITAL;
        float base = dot ? y + size + gap : y + size * 0.35f;
        float top = dot ? y - gap : base - size;
        if (!placer.place(l.text, x - half - gap, top - gap / 2, x + half + gap, base + gap)) return;
        if (dot) {
            flat.setStyle(Paint.Style.FILL);
            flat.setColor(colors.fill(l.kind));
            canvas.drawCircle(x, y, 5 * unit, flat);
        }
        text.setTextSize(size);
        text.setStyle(Paint.Style.STROKE);
        text.setStrokeWidth(halo);
        text.setColor(colors.halo);
        canvas.drawText(l.text, x, base, text);
        text.setStyle(Paint.Style.FILL);
        text.setColor(colors.label);
        canvas.drawText(l.text, x, base, text);
    }

    private void car(Canvas canvas) {
        if (!camera.hasCar) return;
        double world = camera.world(store.tilePixels);
        double dx = (camera.carX - camera.x) * world;
        double dy = (camera.carY - camera.y) * world;
        double r = Math.toRadians(camera.bearing);
        double c = Math.cos(r);
        double s = Math.sin(r);
        double x = anchorX() + dx * c + dy * s;
        double y = anchorY() + dy * c - dx * s;
        if (x < -50 * unit || y < -50 * unit || x > getWidth() + 50 * unit || y > getHeight() + 50 * unit) return;
        canvas.save();
        canvas.translate((float) x, (float) y);
        boolean round = Double.isNaN(camera.course);
        if (!round) canvas.rotate((float) (camera.course - camera.bearing));
        for (int pass = 0; pass < 2; pass++) {
            flat.setStyle(pass == 0 ? Paint.Style.STROKE : Paint.Style.FILL);
            flat.setStrokeWidth(5 * unit);
            flat.setStrokeJoin(Paint.Join.ROUND);
            flat.setColor(pass == 0 ? palette.surface : stale ? palette.textDim : palette.accent);
            if (round) canvas.drawCircle(0, 0, 10 * unit, flat);
            else canvas.drawPath(arrow, flat);
        }
        canvas.restore();
    }

    private void credit(Canvas canvas, int h) {
        if (credit == null) return;
        float top = h - credit.getHeight() - 2 * gap;
        flat.setStyle(Paint.Style.FILL);
        flat.setColor(Palette.alpha(colors.halo, 215));
        canvas.drawRect(0, top - gap / 2, creditWidth + 3 * gap, h, flat);
        canvas.save();
        canvas.translate(1.5f * gap, top + gap / 2);
        credit.draw(canvas);
        canvas.restore();
    }

    float creditHeight() {
        return credit == null ? 0 : credit.getHeight() + 3 * gap;
    }

    @Override
    @SuppressLint("ClickableViewAccessibility") // The gesture detector calls performClick().
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            listener.onTouch(true);
        }
        // Two fingers zoom on the home screen too.
        if ((moves && action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN)
                && getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        pinch.onTouchEvent(event);
        gestures.onTouchEvent(event);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) listener.onTouch(false);
        return true;
    }

    private final class Touch extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(MotionEvent e) {
            return true;
        }

        @Override
        public boolean onSingleTapConfirmed(MotionEvent e) {
            return performClick();
        }

        @Override
        public boolean onDoubleTap(MotionEvent e) {
            camera.zoomBy(1);
            invalidate();
            return true;
        }

        @Override
        public boolean onScroll(MotionEvent first, MotionEvent now, float dx, float dy) {
            if (!moves || pinch.isInProgress() && camera.following) return true;
            camera.pan(-dx, -dy, store.tilePixels);
            invalidate();
            return true;
        }
    }

    private final class Pinch extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector d) {
            camera.pinch(d.getScaleFactor(), d.getFocusX() - anchorX(), d.getFocusY() - anchorY(), store.tilePixels);
            invalidate();
            return true;
        }
    }
}
