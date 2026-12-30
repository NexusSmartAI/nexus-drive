/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.Fix;

/**
 * Where the map looks: follows the car, moves smoothly between fixes, and lets the user pan and zoom. Positions
 * are in the world square 0..1, times in milliseconds of the elapsedRealtime scale. Free of Android.
 */
final class MapCamera {
    static final double MIN_ZOOM = 4;
    static final double MAX_ZOOM = 19;
    static final double DEFAULT_ZOOM = 16;
    /** After this time without a new fix the car symbol stops moving on. */
    static final long PREDICT_MS = 1500;
    /** Below this speed the direction from GPS is noise. */
    private static final float MIN_TURN_SPEED = 1.5f;
    private static final double JUMP_M = 400;
    /** Of a tile with 256 pixels. */
    static final double SETTLED_PX = 0.2;
    private static final double MOVE_S = 0.35;
    private static final double TURN_S = 0.45;
    private static final double ZOOM_S = 0.12;

    double x = 0.5;
    double y = 0.5;
    double zoom = DEFAULT_ZOOM;
    /** Direction that is up on the screen, 0 to 360. */
    double bearing;
    boolean following = true;
    boolean hasCar;
    double carX;
    double carY;
    /** Direction of travel; NaN while unknown. */
    double course = Double.NaN;

    private boolean headingUp;
    private double wantedZoom = DEFAULT_ZOOM;
    private double wantedCourse = Double.NaN;
    private double fixX;
    private double fixY;
    private double speedX;
    private double speedY;
    private long fixMs;
    private long lastMs = Long.MIN_VALUE;

    void setHeadingUp(boolean on) {
        headingUp = on;
    }

    boolean isHeadingUp() {
        return headingUp;
    }

    /** Shows a place without a car, for example the last view. */
    void look(double newX, double newY, double newZoom) {
        x = unit(newX);
        y = unit(newY);
        zoom = limit(newZoom);
        wantedZoom = zoom;
    }

    void fix(Fix fix) {
        double nx = Mercator.x(fix.longitude);
        double ny = Mercator.y(fix.latitude);
        if (Double.isNaN(nx) || Double.isNaN(ny)) return;
        fixX = unit(nx);
        fixY = unit(ny);
        fixMs = fix.elapsedMs;
        boolean moving = fix.speed >= MIN_TURN_SPEED && !Float.isNaN(fix.bearing);
        speedX = 0;
        speedY = 0;
        if (moving) {
            wantedCourse = turn(fix.bearing);
            double units = fix.speed * Mercator.unitsPerMetre(fixY);
            speedX = Math.sin(Math.toRadians(wantedCourse)) * units;
            speedY = -Math.cos(Math.toRadians(wantedCourse)) * units;
        }
        if (!hasCar) {
            hasCar = true;
            carX = fixX;
            carY = fixY;
        }
    }

    /**
     * Moves everything on to the given time.
     *
     * @return true when another frame is needed soon
     */
    boolean step(long now) {
        double seconds = lastMs == Long.MIN_VALUE ? 0 : Math.max(0, Math.min(500, now - lastMs)) / 1000.0;
        lastMs = now;
        boolean busy = false;
        if (hasCar) {
            long age = Math.max(0, Math.min(PREDICT_MS, now - fixMs));
            double toX = unit(fixX + speedX * age / 1000);
            double toY = unit(fixY + speedY * age / 1000);
            double part = 1 - Math.exp(-seconds / MOVE_S);
            double metre = Mercator.unitsPerMetre(toY);
            double far = Math.hypot(toX - carX, toY - carY);
            // Nobody sees the last fifth of a pixel, but the way to it costs many pictures while the car stands.
            if (far > JUMP_M * metre || far < SETTLED_PX / 256 / Math.pow(2, zoom)) {
                carX = toX;
                carY = toY;
            } else {
                carX += (toX - carX) * part;
                carY += (toY - carY) * part;
                busy = true;
            }
            busy |= age < PREDICT_MS && (speedX != 0 || speedY != 0);
            if (!Double.isNaN(wantedCourse)) {
                if (Double.isNaN(course)) course = wantedCourse;
                double left = difference(course, wantedCourse);
                busy |= Math.abs(left) > 0.3;
                course = Math.abs(left) <= 0.3 ? wantedCourse
                        : turn(course + left * (1 - Math.exp(-seconds / TURN_S)));
            }
            if (following) {
                x = carX;
                y = carY;
            }
        }
        busy |= stepView(seconds);
        return busy;
    }

    private boolean stepView(double seconds) {
        boolean busy = false;
        double rest = wantedZoom - zoom;
        if (Math.abs(rest) < 0.004) {
            zoom = wantedZoom;
        } else {
            zoom += rest * (1 - Math.exp(-seconds / ZOOM_S));
            busy = true;
        }
        if (following || !headingUp) {
            double up = headingUp ? (Double.isNaN(course) ? bearing : course) : 0;
            double left = difference(bearing, up);
            if (Math.abs(left) <= 0.3) {
                bearing = up;
            } else {
                bearing = turn(bearing + left * (1 - Math.exp(-seconds / (TURN_S / 2))));
                busy = true;
            }
        }
        return busy;
    }

    /** The finger moved by this many pixels; the map goes with it. */
    void pan(double dx, double dy, int tilePixels) {
        following = false;
        double r = Math.toRadians(bearing);
        double world = world(tilePixels);
        x = unit(x - (dx * Math.cos(r) - dy * Math.sin(r)) / world);
        y = unit(y - (dx * Math.sin(r) + dy * Math.cos(r)) / world);
    }

    /** Zooms at once by a factor and keeps the point at (dx, dy) pixels from the anchor in place. */
    void pinch(double factor, double dx, double dy, int tilePixels) {
        if (!(factor > 0) || Double.isInfinite(factor)) return;
        double before = world(tilePixels);
        zoom = limit(zoom + Math.log(factor) / Math.log(2));
        wantedZoom = zoom;
        if (following) return;
        double after = world(tilePixels);
        double r = Math.toRadians(bearing);
        double keep = 1 / before - 1 / after;
        x = unit(x + (dx * Math.cos(r) - dy * Math.sin(r)) * keep);
        y = unit(y + (dx * Math.sin(r) + dy * Math.cos(r)) * keep);
    }

    /** Zooms smoothly by whole or half levels. */
    void zoomBy(double levels) {
        wantedZoom = limit(wantedZoom + levels);
    }

    /** Goes back to the car. */
    void recentre() {
        following = true;
    }

    /** Pixels of the whole world at the present zoom. */
    double world(int tilePixels) {
        return tilePixels * Math.pow(2, zoom);
    }

    private static double limit(double zoom) {
        return Double.isNaN(zoom) ? DEFAULT_ZOOM : Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom));
    }

    private static double unit(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double turn(double degrees) {
        double d = degrees % 360;
        return d < 0 ? d + 360 : d;
    }

    /** The shorter way from one direction to another, -180 to 180. */
    static double difference(double from, double to) {
        double d = turn(to - from);
        return d > 180 ? d - 360 : d;
    }
}
