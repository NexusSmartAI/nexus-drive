/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import com.hadesvault.nexusdrive.core.Core;

/** Whether the player is on Wi-Fi or mobile data and whether Bluetooth is on. Listens only between start and stop. */
final class Connections {
    enum Net { NONE, WIFI, MOBILE, BLUETOOTH }

    private final Core core;
    private final Runnable changed;
    private Net net = Net.NONE;
    private boolean bluetooth;
    private ConnectivityManager.NetworkCallback callback;
    private BroadcastReceiver receiver;

    Connections(Core core, Runnable changed) {
        this.core = core;
        this.changed = changed;
    }

    Net net() {
        return net;
    }

    boolean bluetooth() {
        return bluetooth;
    }

    void start() {
        stop();
        net = Net.NONE;
        watchNetwork();
        watchBluetooth();
        changed.run();
    }

    void stop() {
        if (callback != null) {
            ConnectivityManager cm = network();
            try {
                if (cm != null) cm.unregisterNetworkCallback(callback);
            } catch (RuntimeException e) {
                core.report("network_events", e);
            }
            callback = null;
        }
        if (receiver != null) {
            core.app().unregisterReceiver(receiver);
            receiver = null;
        }
    }

    private ConnectivityManager network() {
        return (ConnectivityManager) core.app().getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    private void watchNetwork() {
        ConnectivityManager cm = network();
        if (cm == null) return;
        ConnectivityManager.NetworkCallback mine = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onCapabilitiesChanged(Network network, NetworkCapabilities c) {
                boolean wifi = c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                        || c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
                set(this, wifi ? Net.WIFI
                        : c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? Net.MOBILE
                        : c.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) ? Net.BLUETOOTH : Net.NONE);
            }

            @Override
            public void onLost(Network network) {
                set(this, Net.NONE);
            }
        };
        try {
            cm.registerDefaultNetworkCallback(mine, new Handler(Looper.getMainLooper()));
            callback = mine;
        } catch (RuntimeException e) {
            // Some players limit the count of callbacks; the icon is not worth more.
            core.report("network_events", e);
        }
    }

    private void set(ConnectivityManager.NetworkCallback from, Net now) {
        // A message may still be on its way after stop().
        if (from != callback || now == net) return;
        net = now;
        changed.run();
    }

    private void watchBluetooth() {
        bluetooth = bluetoothOn();
        BroadcastReceiver mine = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                boolean on = bluetoothOn();
                if (on == bluetooth) return;
                bluetooth = on;
                changed.run();
            }
        };
        SystemEvents.register(core.app(), mine, new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED));
        receiver = mine;
    }

    private boolean bluetoothOn() {
        try {
            BluetoothManager m = (BluetoothManager) core.app().getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter a = m == null ? null : m.getAdapter();
            return a != null && a.isEnabled();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Receivers for messages of Android itself; other apps cannot reach them on new versions. */
    static final class SystemEvents {
        private SystemEvents() {
        }

        static void register(Context c, BroadcastReceiver r, IntentFilter f) {
            if (Build.VERSION.SDK_INT >= 33) c.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED);
            else c.registerReceiver(r, f);
        }
    }
}
