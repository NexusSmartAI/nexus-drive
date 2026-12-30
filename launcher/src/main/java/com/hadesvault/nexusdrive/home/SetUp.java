/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.info.RadarSetUp;
import com.hadesvault.radar.RadarNeeds;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The Android side of the one-tap set-up; the order of its steps is in SetUpChain. Main thread only. */
final class SetUp {
    /** Radar was told, and has not answered yet. */
    private static boolean telling;

    private SetUp() {
    }

    static SetUpChain chain(Core core) {
        return new SetUpChain(core.settings());
    }

    /** The permissions that are still missing. The camera is not one of them: Radar asks for it where it needs one. */
    static List<String> missing(Context c) {
        List<String> out = new ArrayList<>();
        for (String p : wanted(Build.VERSION.SDK_INT, RadarNeeds.atFirst(c))) {
            if (c.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) out.add(p);
        }
        // The choice of single videos, from Android 14 on, is of no use beside the permission for all.
        if (!out.contains(RadarNeeds.FILES)) out.removeAll(Arrays.asList(RadarNeeds.fileQuestion()));
        return out;
    }

    /** @param radar what Radar needs on this player: the position, and the files where it reads the video of a 360 app */
    static List<String> wanted(int sdk, List<String> radar) {
        List<String> out = new ArrayList<>(radar);
        // Speed, map and weather need the position too, also when Radar should do without it one day.
        for (String p : new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}) {
            if (!out.contains(p)) out.add(p);
        }
        if (sdk >= 31) out.add(Manifest.permission.BLUETOOTH_CONNECT);
        return out;
    }

    /** Tells Radar that its notice was read, until Radar has saved it once. It starts then, where it can. */
    static void tellRadar(Core core) {
        SetUpChain chain = chain(core);
        if (telling || !chain.radarWaits(missing(core.app()))) return;
        telling = true;
        RadarSetUp.noticeRead(core.app(), View360.present(core.app()), saved -> {
            telling = false;
            // Without an answer it is told again the next time home is shown.
            if (saved) chain.radarHeard();
        });
    }

    /** From the settings. */
    static void openAgain(Activity a, Core core) {
        chain(core).again();
        a.startActivity(new Intent(a, FirstRunActivity.class));
    }
}
