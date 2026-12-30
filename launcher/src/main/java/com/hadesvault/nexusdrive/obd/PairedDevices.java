/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** The devices that are paired in Android. This app never searches for others. */
final class PairedDevices {
    private static final int MAX = 30;
    private static final int MAX_NAME = 40;

    final List<String> addresses = new ArrayList<>();
    /** What the user reads, in the same order. */
    final List<String> names = new ArrayList<>();

    /** The bare names, in the same order. */
    final List<String> plain = new ArrayList<>();

    private PairedDevices() {
    }

    /** Empty when Bluetooth is off, missing or not allowed. */
    static PairedDevices of(Context context) {
        PairedDevices out = new PairedDevices();
        if (!AdapterSocket.mayUseBluetooth(context)) return out;
        BluetoothManager manager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter radio = manager == null ? null : manager.getAdapter();
        if (radio == null) return out;
        try {
            for (BluetoothDevice d : radio.getBondedDevices()) {
                if (out.names.size() == MAX || AdapterAddress.bluetooth(d.getAddress()) == null) continue;
                out.addresses.add(d.getAddress());
                String name = d.getName();
                out.names.add(label(name, d.getAddress()));
                out.plain.add(name == null ? "" : name);
            }
        } catch (SecurityException e) {
            out.addresses.clear();
            out.names.clear();
            out.plain.clear();
        }
        return out;
    }

    /** The name comes from the other device, so it is cleaned. The end of the address tells twins apart. */
    static String label(String name, String address) {
        String clean = name == null ? "" : name.replaceAll("\\p{C}", "").trim();
        if (clean.isEmpty()) return address;
        if (clean.length() > MAX_NAME) clean = clean.substring(0, MAX_NAME);
        return clean + " (" + address.substring(address.length() - 5) + ")";
    }
}
