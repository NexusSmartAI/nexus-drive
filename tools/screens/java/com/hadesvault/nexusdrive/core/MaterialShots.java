/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.graphics.Bitmap;

import screens.Shots;

/** The material by itself: ground, tiles, keys, fields and a ring. */
final class MaterialShots {
    static void shots(Shots s) {
        for (Theme t : Theme.values()) {
            s.add((t.ordinal() + 1) + "-material", () -> {
                Still still = (m, w, h) -> {
                    m.tile(84, 62, 540, 148, 20);
                    m.tile(84, 221, 540, 486, 20);
                    m.tile(904, 221, 364, 486, 20);
                    m.well(94, 231, 520, 64, 13);
                    m.key(98, 235, 256, 56, 10);
                    m.disc(354, 112, 101);
                    m.wellRound(1086, 418, 90);
                    m.lit(Shapes.arc(1086, 418, 80, -135, 40), 8);
                    m.key(680, 300, 64, 64, 14, m.p.button0, m.p.button1);
                    m.app(780, 304, 56, m.p.main0, m.p.main1);
                    CarArt.own(m, 900, 420, 0.86f, 0);
                    CarArt.other(m, 780, 430, 0.8f, 0);
                    CarArt.own(m, 1068, 162, 0.27f, 90);
                };
                Bitmap b = StillView.draw(null, null, still, Palette.of(t), 1, 1280, 720, false);
                return b.image();
            });
        }
    }
}
