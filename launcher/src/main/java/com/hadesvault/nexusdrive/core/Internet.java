/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.RouteInfo;
import android.os.Handler;
import android.os.Looper;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Finds the network with internet, for example the one that a phone shares by Wi-Fi hotspot or Bluetooth. Android does
 * the sharing; this class only chooses. It opens no connection itself: that is the work of Https.
 */
public final class Internet {
    /** UNCHECKED: there is a network, but Android has not confirmed the internet. Some players block that check. */
    public enum State { NONE, UNCHECKED, READY }

    public enum Way { NONE, WIFI, BLUETOOTH, MOBILE, CABLE, OTHER }

    public interface Listener {
        /** @param came true when a network with internet has appeared, about a second ago */
        void changed(boolean came);
    }

    private static final int NO = -1;
    private static final int CONFIRMED = 8;
    private static final int STANDARD = 4;
    private static final int NO_LOGIN_PAGE = 2;
    /** After its appearance a network needs a moment for addresses and names. */
    private static final long SETTLE_MS = 1000;
    /** A network that has just failed is tried last for so long. */
    private static final long FAILED_MS = 5 * 60000;

    private final Context app;
    private final Exec exec;
    /** Address of an OBD adapter in the local network, or null. Any thread. */
    private final Supplier<byte[]> adapter;
    private final BiConsumer<String, Throwable> report;
    private final List<Listener> listeners = new ArrayList<>();
    /** Which networks have been usable, and whether confirmed. Kept while nobody listens. Main thread only. */
    private final Map<Network, Boolean> known = new HashMap<>();
    private final Map<Network, Long> failed = new ConcurrentHashMap<>();
    private final Kept<Network> kept = new Kept<>();
    private ConnectivityManager.NetworkCallback callback;
    private Cancel settling = Cancel.NONE;

    /**
     * Gives out the same object for the same thing each time. Android makes a new Network object with each question,
     * and every such object has open lines of its own: without this no request could use the line of the last one,
     * and the unused lines would stay open side by side. Any thread.
     */
    static final class Kept<T> {
        private final Map<T, T> first = new HashMap<>();

        /** What is not in the list any more is forgotten. */
        synchronized List<T> of(List<T> now) {
            first.keySet().retainAll(now);
            List<T> out = new ArrayList<>();
            for (T one : now) {
                T old = first.putIfAbsent(one, one);
                out.add(old == null ? one : old);
            }
            return out;
        }
    }

    Internet(Context app, Exec exec, Supplier<byte[]> adapter, BiConsumer<String, Throwable> report) {
        this.app = app;
        this.exec = exec;
        this.adapter = adapter;
        this.report = report;
    }

    Context app() {
        return app;
    }

    /**
     * How good a network is for the internet; below 0 it must not be used.
     *
     * @param internet  Android expects internet there
     * @param confirmed Android has reached the internet through it
     * @param standard  Android uses it for all apps
     * @param loginPage a page in the browser stands before the internet
     * @param adapter   the chosen OBD adapter is in it
     */
    static int score(boolean internet, boolean confirmed, boolean standard, boolean loginPage, boolean adapter) {
        // The Wi-Fi of an adapter leads nowhere, although Android first expects internet in every Wi-Fi.
        if (adapter && !confirmed) return NO;
        // Some players give wrong facts, so the standard network is worth a try in any case.
        if (!internet && !standard) return NO;
        return (confirmed ? CONFIRMED : 0) + (standard ? STANDARD : 0) + (loginPage ? 0 : NO_LOGIN_PAGE);
    }

    /** The networks to try, best first. Any thread. */
    List<Network> ways() {
        List<Network> out = new ArrayList<>();
        ConnectivityManager cm = manager();
        if (cm == null) return out;
        Map<Network, Integer> scores = new HashMap<>();
        long now = Core.elapsed();
        try {
            for (Network n : kept.of(Arrays.asList(cm.getAllNetworks()))) {
                int score = score(cm, n);
                if (score < 0) continue;
                Long bad = failed.get(n);
                if (bad != null && now - bad < FAILED_MS) score -= 100;
                scores.put(n, score);
                out.add(n);
            }
        } catch (RuntimeException e) {
            report.accept("network_list", e);
        }
        out.sort((a, b) -> scores.get(b) - scores.get(a));
        return out;
    }

    private int score(ConnectivityManager cm, Network n) {
        NetworkCapabilities can = cm.getNetworkCapabilities(n);
        if (can == null) return NO;
        return score(can.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                can.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED), n.equals(cm.getActiveNetwork()),
                can.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL), holdsAdapter(cm, n));
    }

    private boolean holdsAdapter(ConnectivityManager cm, Network n) {
        byte[] address = adapter.get();
        if (address == null) return false;
        try {
            return leadsTo(cm.getLinkProperties(n), InetAddress.getByAddress(address));
        } catch (UnknownHostException e) {
            return false;
        }
    }

    /** Whether the address is in the local network itself, not somewhere behind its router. */
    public static boolean leadsTo(LinkProperties link, InetAddress ip) {
        if (link == null) return false;
        for (RouteInfo route : link.getRoutes()) {
            if (!route.isDefaultRoute() && route.matches(ip)) return true;
        }
        return false;
    }

    /** Any thread. */
    void worked(Network n) {
        failed.remove(n);
    }

    /** Any thread. */
    void didNotWork(Network n) {
        failed.put(n, Core.elapsed());
    }

    /** Asks Android each time. */
    public State state() {
        ConnectivityManager cm = manager();
        List<Network> ways = ways();
        if (cm == null || ways.isEmpty()) return State.NONE;
        for (Network n : ways) {
            NetworkCapabilities can = cm.getNetworkCapabilities(n);
            if (can != null && can.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return State.READY;
        }
        return State.UNCHECKED;
    }

    /** How the best network reaches the player. */
    public Way way() {
        ConnectivityManager cm = manager();
        List<Network> ways = ways();
        if (cm == null || ways.isEmpty()) return Way.NONE;
        NetworkCapabilities can = cm.getNetworkCapabilities(ways.get(0));
        return can == null ? Way.OTHER : way(can.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                can.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH),
                can.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                can.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    static Way way(boolean wifi, boolean bluetooth, boolean mobile, boolean cable) {
        return wifi ? Way.WIFI : bluetooth ? Way.BLUETOOTH : mobile ? Way.MOBILE : cable ? Way.CABLE : Way.OTHER;
    }

    /** Listens to Android only while somebody listens here. Call it only while something waits for it. */
    public Cancel listen(Listener l) {
        listeners.add(l);
        if (listeners.size() == 1) begin();
        return () -> {
            if (listeners.remove(l) && listeners.isEmpty()) end();
        };
    }

    private void begin() {
        ConnectivityManager cm = manager();
        if (cm == null) return;
        ConnectivityManager.NetworkCallback mine = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onCapabilitiesChanged(Network n, NetworkCapabilities can) {
                if (callback == this) look(n);
            }

            @Override
            public void onLinkPropertiesChanged(Network n, LinkProperties link) {
                if (callback == this) look(n);
            }

            @Override
            public void onLost(Network n) {
                failed.remove(n);
                if (callback == this && known.remove(n) != null) tell(false);
            }
        };
        try {
            // Networks that ended while nobody listened.
            List<Network> now = Arrays.asList(cm.getAllNetworks());
            known.keySet().retainAll(now);
            failed.keySet().retainAll(now);
            cm.registerNetworkCallback(new NetworkRequest.Builder()
                            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), mine,
                    new Handler(Looper.getMainLooper()));
            callback = mine;
        } catch (RuntimeException e) {
            // Weather and map then find a new network with their own timers, only later.
            report.accept("network_watch", e);
        }
    }

    private void end() {
        settling.cancel();
        settling = Cancel.NONE;
        if (callback == null) return;
        try {
            manager().unregisterNetworkCallback(callback);
        } catch (RuntimeException e) {
            report.accept("network_watch", e);
        }
        callback = null;
    }

    private void look(Network n) {
        ConnectivityManager cm = manager();
        int score = score(cm, n);
        Boolean before = known.get(n);
        if (score < 0) {
            if (known.remove(n) != null) tell(false);
            return;
        }
        boolean confirmed = score >= CONFIRMED;
        known.put(n, confirmed);
        if (before != null && (before || !confirmed)) return;
        // New, or confirmed only now.
        failed.remove(n);
        settling.cancel();
        settling = exec.later(SETTLE_MS, () -> tell(true));
    }

    private void tell(boolean came) {
        for (Listener l : listeners.toArray(new Listener[0])) {
            if (!listeners.contains(l)) continue;
            try {
                l.changed(came);
            } catch (RuntimeException e) {
                // One listener that fails must not stop the others.
                report.accept("network_listener", e);
            }
        }
    }

    private ConnectivityManager manager() {
        return (ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE);
    }
}
