package com.hadesvault.nexusdrive.map;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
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
    private static final long FRAME_MS = 30;
    private static final int PARENT_LEVELS = 4;
    /** On the home screen the card has little room; the full screen uses the normal smallest size. */
    private static final int CREDIT_SMALL_SP = 14;
    /** The buttons at the right edge with their margins. The credit line stays beside them. */
    private static final int BUTTONS_DP = 76;

    interface Listener {
        /** The user has moved the map or let go of it. */
        void onTouch(boolean down);
    }

    final MapCamera camera = new MapCamera();
    private final MapStore store;
    private final Listener listener;
    private final TilePlan plan = new TilePlan();
    private final LabelPlacer placer = new LabelPlacer();
    private final Tile[] shown = new Tile[TilePlan.MAX_TILES];
    private final long[] missing = new long[TilePlan.MAX_TILES];
    /** One object for all frames: tells the store after the frame which tiles are missing. */
    private final Runnable wish = this::tellMissing;
    private int lacking;
    private boolean wishWaits;
    private boolean wished;
    private final Rect source = new Rect();
    private final RectF target = new RectF();
    private final Paint picture = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint flat = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint creditPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();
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
    private double cos;
    private double sin;

    MapView(Context context, MapStore store, Palette palette, boolean fullScreen, Listener listener) {
        super(context);
        this.store = store;
        this.listener = listener;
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
        invalidate();
    }

    void setActive(boolean on) {
        active = on;
        if (on) invalidate();
    }

    /** The position is old: the car symbol turns grey. */
    void setStale(boolean old) {
        if (stale == old) return;
        stale = old;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        String line = getResources().getString(R.string.map_credit);
        int room = Math.max(1, w - Math.round(3 * gap) - Ui.dp(getContext(), BUTTONS_DP));
        int width = Math.min(room, (int) Math.ceil(creditPaint.measureText(line)) + 1);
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
        canvas.drawColor(colors.outside);
        MapHeader header = store.header();
        if (header != null) {
            double r = Math.toRadians(camera.bearing);
            cos = Math.cos(r);
            sin = Math.sin(r);
            plan.compute(camera, w, h, anchorX(), anchorY(), store.tilePixels, store.maxTiles, header.minZoom,
                    colors.night);
            tiles(canvas);
            names(canvas, w, h);
        }
        car(canvas);
        credit(canvas, h);
        if (busy && active) postInvalidateDelayed(FRAME_MS);
    }

    private void tiles(Canvas canvas) {
        double world = camera.world(store.tilePixels);
        double size = world / (1 << plan.zoom);
        lacking = 0;
        canvas.save();
        canvas.translate(anchorX(), anchorY());
        canvas.rotate((float) -camera.bearing);
        for (int i = 0; i < plan.count; i++) {
            long key = plan.keys[i];
            float left = (float) (TileKey.x(key) * size - camera.x * world);
            float top = (float) (TileKey.y(key) * size - camera.y * world);
            // Half a pixel more on each side, so that no gaps shine through on a turned map.
            target.set(left - 0.5f, top - 0.5f, (float) (left + size) + 0.5f, (float) (top + size) + 0.5f);
            Tile tile = store.tile(key);
            shown[i] = tile;
            if (tile == null) {
                missing[lacking++] = key;
                coarse(canvas, key);
            } else if (tile.bitmap == null) {
                flat.setColor(tile.color);
                flat.setStyle(Paint.Style.FILL);
                canvas.drawRect(target, flat);
            } else {
                canvas.drawBitmap(tile.bitmap, null, target, picture);
            }
        }
        canvas.restore();
        // Starting work allocates memory, so it does not belong into the frame.
        if (!wishWaits && (lacking > 0 || wished)) wishWaits = post(wish);
    }

    private void tellMissing() {
        wishWaits = false;
        wished = lacking > 0;
        store.want(this, missing, lacking);
    }

    /** Until the tile is ready, shows the matching part of a coarser one. */
    private void coarse(Canvas canvas, long key) {
        for (int up = 1; up <= PARENT_LEVELS && up <= TileKey.zoom(key); up++) {
            Tile tile = store.tile(TileKey.parent(key, up));
            if (tile == null) continue;
            if (tile.bitmap == null) {
                flat.setColor(tile.color);
                flat.setStyle(Paint.Style.FILL);
                canvas.drawRect(target, flat);
                return;
            }
            int part = store.tilePixels >> up;
            int x = (TileKey.x(key) & (1 << up) - 1) * part;
            int y = (TileKey.y(key) & (1 << up) - 1) * part;
            source.set(x, y, x + part, y + part);
            canvas.drawBitmap(tile.bitmap, source, target, picture);
            return;
        }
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
        if (action == MotionEvent.ACTION_DOWN) listener.onTouch(true);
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
            // Nothing around the map may take over the movement.
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            if (pinch.isInProgress() && camera.following) return true;
            camera.pan(-dx, -dy, store.tilePixels);
            invalidate();
            return true;
        }
    }

    private final class Pinch extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector d) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            camera.pinch(d.getScaleFactor(), d.getFocusX() - anchorX(), d.getFocusY() - anchorY(), store.tilePixels);
            invalidate();
            return true;
        }
    }
}
