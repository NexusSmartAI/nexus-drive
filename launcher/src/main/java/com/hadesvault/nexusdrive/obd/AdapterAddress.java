/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Where the chosen adapter is. Checked when it is made: a Wi-Fi address outside a private network cannot exist. */
final class AdapterAddress {
    enum Kind {
        /** Look among the paired devices for one with a usual name. */
        AUTO, NONE, BLUETOOTH, WIFI
    }

    private static final Pattern MAC = Pattern.compile("[0-9A-F]{2}(:[0-9A-F]{2}){5}");
    // No leading zeros: some programs read them as octal numbers.
    private static final String BYTE = "(0|[1-9][0-9]{0,2})";
    private static final Pattern IP_PORT = Pattern.compile(
            BYTE + "\\." + BYTE + "\\." + BYTE + "\\." + BYTE + ":([1-9][0-9]{0,4})");

    final Kind kind;
    /** Bluetooth: the address as Android writes it. Otherwise null. */
    final String mac;
    private final byte[] ip;
    final int port;

    private AdapterAddress(Kind kind, String mac, byte[] ip, int port) {
        this.kind = kind;
        this.mac = mac;
        this.ip = ip;
        this.port = port;
    }

    /** @return null when it is not a Bluetooth address */
    static AdapterAddress bluetooth(String mac) {
        if (mac == null || !MAC.matcher(mac).matches()) return null;
        return new AdapterAddress(Kind.BLUETOOTH, mac, null, 0);
    }

    /**
     * @param text numbers only, for example "192.168.0.10:35000". Names are not looked up.
     * @return null when it is not a private IPv4 address (10/8, 172.16/12, 192.168/16) with a port
     */
    static AdapterAddress wifi(String text) {
        if (text == null || text.length() > 21) return null;
        Matcher m = IP_PORT.matcher(text);
        if (!m.matches()) return null;
        byte[] ip = new byte[4];
        int[] n = new int[4];
        for (int i = 0; i < 4; i++) {
            n[i] = Integer.parseInt(m.group(i + 1));
            if (n[i] > 255) return null;
            ip[i] = (byte) n[i];
        }
        int port = Integer.parseInt(m.group(5));
        boolean privateNet = n[0] == 10 || n[0] == 172 && n[1] >= 16 && n[1] <= 31 || n[0] == 192 && n[1] == 168;
        if (!privateNet || n[3] == 0 || n[3] == 255 || port > 65535) return null;
        return new AdapterAddress(Kind.WIFI, null, ip, port);
    }

    /** Whether a network with these ways of transport may lead to the adapter. A VPN also lists what it runs on. */
    static boolean localNetwork(boolean wifi, boolean cable, boolean mobile, boolean vpn) {
        return (wifi || cable) && !mobile && !vpn;
    }

    /** Wi-Fi: the four bytes of the address. */
    byte[] ip() {
        return ip.clone();
    }
}
