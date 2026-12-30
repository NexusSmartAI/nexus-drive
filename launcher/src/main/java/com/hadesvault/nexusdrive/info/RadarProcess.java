/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Reversing;
import com.hadesvault.radar.RadarHost;
import com.hadesvault.radar.client.RadarContract;
import com.hadesvault.radar.core.Base;
import com.hadesvault.radar.outside.StartReceiver;
import com.hadesvault.radar.ui.RadarPages;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

/**
 * The built-in Radar runs in a process of its own, so that a fault or a lack of memory in its detector cannot take the home
 * screen down. Its settings, faults and engine live only there; the home screen reaches it only through the panel. There is
 * no Core in that process: nothing of the launcher may be used there except this class and Reversing, which needs no Core.
 */
public final class RadarProcess {
    /** As android:process in the manifest. */
    static final String NAME = ":radar";
    /** Sent to our own app when Radar has begun to run, for a card that has let its connection go. */
    static final String STARTED = "com.hadesvault.nexusdrive.action.RADAR_STARTED";

    private RadarProcess() {
    }

    /** Whether the code runs in the process of Radar now. */
    public static boolean here() {
        return is(name());
    }

    /** When Android does not tell the name, it is the home screen: that one must always work. */
    static boolean is(String process) {
        return process != null && process.endsWith(NAME);
    }

    /** From Application.onCreate(), before anything of Radar starts. */
    public static void begin(Application app) {
        RadarHost.use(new Launcher(Reversing::now));
        // Into Radar's own report. The crash counter for safe mode belongs to the home screen and hears nothing of it.
        Base.of(app).catchCrashes();
    }

    private static String name() {
        if (Build.VERSION.SDK_INT >= 28) return Application.getProcessName();
        byte[] text = new byte[256];
        try (InputStream in = new FileInputStream("/proc/self/cmdline")) {
            return first(text, in.read(text));
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** The file goes on with zeros. */
    static String first(byte[] text, int length) {
        int n = 0;
        while (n < length && text[n] != 0) n++;
        return new String(text, 0, n, StandardCharsets.UTF_8);
    }

    /**
     * The package of the separate app NexusRadar while it is installed and switched on, or null. Both would use the same
     * cameras, so the built-in Radar does not start then. Any process.
     */
    static String otherRadar(Context c) {
        try {
            return c.getPackageManager().getApplicationInfo(RadarContract.PACKAGE, 0).enabled ? RadarContract.PACKAGE : null;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    /** Our word and Radar's word for the same. */
    static com.hadesvault.radar.core.source.Reversing forRadar(Reversing.State now) {
        switch (now) {
            case YES:
                return com.hadesvault.radar.core.source.Reversing.YES;
            case NO:
                return com.hadesvault.radar.core.source.Reversing.NO;
            default:
                return com.hadesvault.radar.core.source.Reversing.UNKNOWN;
        }
    }

    /** What Radar has to know about this launcher. */
    static final class Launcher extends RadarHost {
        private final Supplier<Reversing.State> car;

        Launcher(Supplier<Reversing.State> car) {
            this.car = car;
        }

        @Override
        public boolean ownApp() {
            return false;
        }

        @Override
        public Intent pages(Context c) {
            return RadarPages.intent(c);
        }

        @Override
        public String version(Context c) {
            return c.getString(R.string.info_radar_version, super.version(c));
        }

        @Override
        public String otherRadar(Context c) {
            return RadarProcess.otherRadar(c);
        }

        /**
         * So that Radar can start with the car although the 360 app holds a camera all the time, and never while reversing. Also
         * what wantedView() of the live page goes by, before the turn signal.
         */
        @Override
        public com.hadesvault.radar.core.source.Reversing reversing() {
            return forRadar(car.get());
        }

        @Override
        public void started(Context c) {
            c.sendBroadcast(new Intent(STARTED).setPackage(c.getPackageName()));
        }

        /**
         * Radar tells it each time it starts: the owner has the switch, and beside a 360 app of the maker Radar sets it itself.
         * While it is off, the start of the player does not start this process at all.
         */
        @Override
        public void startsWithCar(Context c, boolean on) {
            c.getPackageManager().setComponentEnabledSetting(new ComponentName(c, StartReceiver.class),
                    on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                    PackageManager.DONT_KILL_APP);
        }
    }
}
