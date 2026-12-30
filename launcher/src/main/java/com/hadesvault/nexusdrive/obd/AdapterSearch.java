/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Finds the adapter among the devices that are paired in Android already. Only a device with one of the usual names of such
 * plugs is ever tried, so a phone or a headset hears nothing from us. Free of Android.
 */
final class AdapterSearch {
    private static final String[] USUAL = {"obd", "elm327", "v-link", "vlink", "veepeak", "vgate", "konnwei"};

    private final List<String> addresses;
    private int at;

    /** @param addresses the ones to try, best first; at least one */
    AdapterSearch(List<String> addresses) {
        this.addresses = new ArrayList<>(addresses);
    }

    static boolean usual(String name) {
        String n = name.toLowerCase(Locale.ROOT).replace('_', '-').replace(' ', '-');
        for (String s : USUAL) if (n.contains(s)) return true;
        return false;
    }

    /** @param before the one that has worked before comes first; may be "" */
    static List<String> likely(List<String> addresses, List<String> names, String before) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < addresses.size(); i++) {
            if (!usual(names.get(i))) continue;
            if (addresses.get(i).equals(before)) out.add(0, before);
            else out.add(addresses.get(i));
        }
        return out;
    }

    /** The next one to try. One at a time, in turn; the pauses between are those of the link. */
    synchronized String next() {
        String s = addresses.get(at % addresses.size());
        at++;
        return s;
    }

    /** The one that was tried last. */
    synchronized String last() {
        return addresses.get(Math.max(0, at - 1) % addresses.size());
    }

    /** It works: after a break of the line the same one is tried first again. */
    synchronized void keep() {
        String good = last();
        addresses.remove(good);
        addresses.add(0, good);
        at = 1;
    }

    /** After keep(): the next attempt goes to the same one. */
    synchronized void again() {
        at = 0;
    }
}
