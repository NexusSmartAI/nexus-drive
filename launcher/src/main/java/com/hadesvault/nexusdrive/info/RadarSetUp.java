/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.hadesvault.radar.outside.SetUpReceiver;

import java.util.function.Consumer;

/**
 * The way of the welcome page to Radar. The settings of Radar are written only in its own process, so the page sends word there
 * and Radar saves it itself. Main thread only.
 */
public final class RadarSetUp {
    private RadarSetUp() {
    }

    /**
     * The owner has read on the welcome page what Radar cannot do. Radar saves that, and starts where nothing else is missing.
     *
     * @param recorder the page spoke of the video of the player's own recorder
     * @param saved    gets true when Radar has saved it, false when nobody has answered
     */
    public static void noticeRead(Context app, boolean recorder, Consumer<Boolean> saved) {
        app.sendOrderedBroadcast(SetUpReceiver.intent(app, recorder), null, new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent intent) {
                boolean done = getResultCode() == SetUpReceiver.SAVED;
                if (done) {
                    // The card may have heard "notice" already and would not ask again by itself.
                    RadarMemory.ONE.opensPages();
                    app.sendBroadcast(new Intent(RadarProcess.STARTED).setPackage(app.getPackageName()));
                }
                saved.accept(done);
            }
        }, null, 0, null, null);
    }
}
