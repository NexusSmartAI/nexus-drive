/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.nio.charset.StandardCharsets;

/** Reads the basic values of the map format from a block of memory and never goes past its end. */
final class ByteCursor {
    private byte[] data = new byte[0];
    private int pos;
    private int end;

    void reset(byte[] bytes, int from, int to) {
        if (from < 0 || to < from || to > bytes.length) throw new IllegalArgumentException("range");
        data = bytes;
        pos = from;
        end = to;
    }

    int position() {
        return pos;
    }

    int end() {
        return end;
    }

    int left() {
        return end - pos;
    }

    /** Moves the end of the readable part. */
    void limit(int newEnd) throws MapFormatException {
        if (newEnd < pos || newEnd > data.length) throw new MapFormatException("bad_length");
        end = newEnd;
    }

    void seek(int to) throws MapFormatException {
        if (to < 0 || to > end) throw new MapFormatException("bad_length");
        pos = to;
    }

    void skip(int count) throws MapFormatException {
        need(count);
        pos += count;
    }

    int u8() throws MapFormatException {
        need(1);
        return data[pos++] & 0xFF;
    }

    int u16() throws MapFormatException {
        need(2);
        int v = (data[pos] & 0xFF) << 8 | data[pos + 1] & 0xFF;
        pos += 2;
        return v;
    }

    int i32() throws MapFormatException {
        return u16() << 16 | u16();
    }

    long i64() throws MapFormatException {
        return (long) i32() << 32 | i32() & 0xFFFFFFFFL;
    }

    /** Unsigned number of variable length: 7 bits per byte, lowest first, top bit set when more follow. */
    int vbeU() throws MapFormatException {
        long v = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            int b = u8();
            v |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) return checked(v);
        }
        throw new MapFormatException("bad_number");
    }

    /** Signed number of variable length: as vbeU, but the last byte has a sign bit (0x40) and 6 bits of value. */
    int vbeS() throws MapFormatException {
        long v = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            int b = u8();
            if ((b & 0x80) == 0) {
                int magnitude = checked(v | (long) (b & 0x3F) << shift);
                return (b & 0x40) == 0 ? magnitude : -magnitude;
            }
            v |= (long) (b & 0x7F) << shift;
        }
        throw new MapFormatException("bad_number");
    }

    String text(int maxBytes) throws MapFormatException {
        int n = vbeU();
        if (n > maxBytes) throw new MapFormatException("bad_text");
        need(n);
        String s = new String(data, pos, n, StandardCharsets.UTF_8);
        pos += n;
        return s;
    }

    void skipText() throws MapFormatException {
        skip(vbeU());
    }

    private void need(int count) throws MapFormatException {
        if (count < 0 || count > end - pos) throw new MapFormatException("truncated");
    }

    private static int checked(long v) throws MapFormatException {
        if (v > Integer.MAX_VALUE) throw new MapFormatException("bad_number");
        return (int) v;
    }
}
