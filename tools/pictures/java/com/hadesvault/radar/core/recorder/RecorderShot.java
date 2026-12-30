/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.core.recorder;

import com.hadesvault.radar.core.source.Place;

import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;

/** For the pictures of the README: a drawn picture of all four views, cut and scaled by the real reader of the recorder's picture. */
public final class RecorderShot {
    private final RecorderPicture picture = new RecorderPicture();

    /** @param all front and rear above, left and right below, as the recorder writes them */
    public RecorderShot(BufferedImage all) {
        int w = all.getWidth();
        int h = all.getHeight();
        ByteBuffer b = ByteBuffer.allocateDirect(w * h * 3 / 2);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = all.getRGB(x, y);
                double red = c >> 16 & 255;
                double blue = c & 255;
                double light = .299 * red + .587 * (c >> 8 & 255) + .114 * blue;
                b.put(y * w + x, (byte) Math.round(16 + light * 219 / 255));
                if ((x | y) % 2 != 0) continue;
                int at = w * h + y / 2 * w + x;
                b.put(at, (byte) Math.round(128 + (blue - light) / 1.772 * 224 / 255));
                b.put(at + 1, (byte) Math.round(128 + (red - light) / 1.402 * 224 / 255));
            }
        }
        Yuv yuv = new Yuv();
        if (!yuv.memory(b, 0, b.capacity(), Yuv.SEMI, w, h, 0, 0)) throw new IllegalStateException("form of the picture");
        set(still(yuv), w, h);
    }

    /** Later versions tell the picture more, for example how many newer ones wait; here that is 0. */
    private void set(Decoder decoder, int w, int h) {
        try {
            for (Method m : RecorderPicture.class.getDeclaredMethods()) {
                if (!m.getName().equals("set")) continue;
                Object[] values = new Object[m.getParameterCount()];
                for (int i = 0; i < values.length; i++) values[i] = m.getParameterTypes()[i] == long.class ? (Object) 1000L : 0;
                values[0] = decoder;
                values[1] = w;
                values[2] = h;
                m.invoke(picture, values);
                return;
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        throw new IllegalStateException("RecorderPicture.set is gone");
    }

    /** A decoder that holds one picture. A proxy, so that a new method of Decoder needs no change here. */
    private static Decoder still(Yuv yuv) {
        return (Decoder) Proxy.newProxyInstance(Decoder.class.getClassLoader(), new Class<?>[]{Decoder.class}, (p, m, a) -> {
            if (m.getName().equals("picture")) return yuv;
            if (m.getReturnType() == boolean.class) return true;
            if (m.getReturnType() == long.class) return Decoder.NONE;
            if (m.getReturnType() == int.class) return 0;
            return null;
        });
    }

    public BufferedImage view(Place place, int w, int h) {
        ViewFrame frame = new ViewFrame(place);
        frame.set(picture, false);
        short[] points = new short[w * h];
        frame.rgb565(points, w, h);
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_USHORT_565_RGB);
        o.getRaster().setDataElements(0, 0, w, h, points);
        return o;
    }
}
