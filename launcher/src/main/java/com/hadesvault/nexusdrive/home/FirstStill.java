/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.TileArt;
import com.hadesvault.nexusdrive.home.HomePlan.Box;

import java.util.ArrayList;
import java.util.List;

/** The picture behind the first page of the settings: tiles, fields and drawings. Words and what can change lie above it. */
final class FirstStill implements Still {
    enum Kind { KEY, ANSWERS, THEME, LINE, MAIN }

    /** Where things stand in a tile, in dp from its lower edge; a row in which one has a note needs more room below. */
    static final int LINE = 62;
    static final int LINE_WITH_NOTE = 72;
    /** The field with the answers: from the upper edge, and inside the well. */
    static final int WELL = 58;
    static final int IN = 4;
    /** For one column the drawings were made. */
    private static final float WIDTH = 305;
    private static final float ROOM = 204;

    private static final class Part {
        final Box box;
        final Kind kind;
        final TileArt art;
        final boolean note;
        final int columns;

        Part(Box box, Kind kind, TileArt art, boolean note, int columns) {
            this.box = box;
            this.kind = kind;
            this.art = art;
            this.note = note;
            this.columns = columns;
        }
    }

    private final List<Part> parts = new ArrayList<>();
    private final int x;
    private final int y;

    /** @param x where the corner of the page lies in the picture */
    FirstStill(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /** @param art null when there is none, or when the view draws it */
    void add(Box box, Kind kind, TileArt art, boolean note, int columns) {
        parts.add(new Part(box, kind, art, note, columns));
    }

    /** Whether the picture would be the same. */
    boolean same(FirstStill o) {
        if (o == null || x != o.x || y != o.y || parts.size() != o.parts.size()) return false;
        for (int i = 0; i < parts.size(); i++) {
            Part a = parts.get(i);
            Part b = o.parts.get(i);
            if (a.kind != b.kind || a.note != b.note || a.columns != b.columns || a.box.left != b.box.left || a.box.top != b.box.top
                    || a.box.width != b.box.width || a.box.height != b.box.height
                    || (a.art == null ? b.art != null : !a.art.same(b.art))) return false;
        }
        return true;
    }

    @Override
    public void draw(Material m, int w, int h) {
        for (Part p : parts) {
            if (p.kind != Kind.MAIN) m.tile(x + p.box.left, y + p.box.top, p.box.width, p.box.height, 20 * m.dp);
        }
        for (Part p : parts) inside(m, p, x + p.box.left, y + p.box.top, p.box.width, p.box.height);
    }

    private static void inside(Material m, Part p, float x, float y, float w, float h) {
        float dp = m.dp;
        switch (p.kind) {
            case KEY:
                float line = h - (p.note ? LINE_WITH_NOTE : LINE) * dp;
                m.across(x + 20 * dp, y + line, w - 40 * dp);
                if (p.art != null) p.art.into(m, x + w / 2, y + line / 2 + dp, scale(w / dp, line / dp, p.columns));
                break;
            case ANSWERS:
            case THEME:
                float top = y + WELL * dp;
                m.well(x + 12 * dp, top, w - 24 * dp, h - 70 * dp, 14 * dp);
                if (p.kind == Kind.THEME) {
                    ThemeTile.draw(m, x + (12 + IN) * dp, top + IN * dp, w - (24 + 2 * IN) * dp, h - (70 + 2 * IN) * dp);
                }
                break;
            case MAIN:
                m.key(x, y, w, h, 20 * dp, m.p.main0, m.p.main1);
                break;
            default:
                break;
        }
    }

    /** Of a drawing in this room, in dp. */
    static float scale(float width, float room, int columns) {
        return Math.min(1, Math.min(width / (WIDTH * columns), (room + 10) / ROOM));
    }
}
