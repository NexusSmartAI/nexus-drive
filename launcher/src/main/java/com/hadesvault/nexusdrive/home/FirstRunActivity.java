/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.res.Configuration;
import android.os.Bundle;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Reversing;

import java.util.Arrays;
import java.util.List;

/**
 * The welcome page: one screen to read and one tap. After it Android asks its own questions, then its choice of the home app
 * opens, and the page closes itself. SetUpChain knows the steps, also after the page was gone in between. Everything else
 * finds itself later: map, 360 app, phone app, OBD adapter, side of the driver and Radar.
 */
public final class FirstRunActivity extends NexusActivity {
    private static final int ASK_ALL = 1;
    private static final String ASKING = "asking";
    /** Android gives its answer before the page is in front again. This much later there is none. */
    private static final long NO_ANSWER_MS = 1500;
    private static final long LOOK_MS = 1000;
    /** So often the page looks whether NexusDrive was chosen in Android's settings. */
    private static final int LOOKS = 180;

    private SetUpChain chain;
    /** Android's questions are open, maybe above an older instance of this page. */
    private boolean asking;
    /** Android has taken its questions back. They come again when the page does, or after a tap. */
    private boolean interrupted;
    private boolean choosing;
    /** The page says that Android does not ask any more, with the way to its settings. */
    private boolean explaining;
    private final PermissionAsk permissions = new PermissionAsk();
    private Cancel later = Cancel.NONE;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        chain = SetUp.chain(core());
        asking = saved != null && saved.getBoolean(ASKING);
        show();
    }

    private void show() {
        setContent(new WelcomeView(this, palette(), SetUp.missing(this), HomeApps.isDefault(this), this::agree, this::skip));
    }

    /** The page stays the same one, because Android's questions may be open above it. */
    @Override
    public void onConfigurationChanged(Configuration now) {
        super.onConfigurationChanged(now);
        show();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean(ASKING, asking);
    }

    @Override
    protected void onStart() {
        super.onStart();
        interrupted = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        choosing = false;
        after(0, null);
        if (asking) {
            after(NO_ANSWER_MS, () -> {
                asking = false;
                goOn(false);
            });
        } else if (!interrupted) {
            goOn(false);
        }
    }

    @Override
    protected void onPause() {
        after(0, null);
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (choosing) look(LOOKS);
    }

    @Override
    protected void onDestroy() {
        after(0, null);
        super.onDestroy();
    }

    /** As "Skip": the notice about Radar stays unread. */
    @Override
    public void onBackPressed() {
        skip();
    }

    private void agree() {
        asking = false;
        chain.agreed();
        goOn(true);
    }

    private void skip() {
        chain.skipped(SetUp.missing(this));
        finish();
    }

    /** The next step, without a tap. @param tapped the user has just tapped, so nothing important covers this page */
    private void goOn(boolean tapped) {
        after(0, null);
        if (!chain.running() || explaining) return;
        SetUp.tellRadar(core());
        List<String> missing = SetUp.missing(this);
        SetUpChain.Step next = chain.next(missing, HomeApps.isDefault(this));
        if (next == SetUpChain.Step.END) {
            chain.ended();
            finish();
        } else if (!tapped && Reversing.now() == Reversing.State.YES) {
            // Nothing new comes up over the reversing view.
            after(LOOK_MS, () -> goOn(false));
        } else if (next == SetUpChain.Step.PERMISSIONS) {
            asking = true;
            permissions.ask(this, ASK_ALL, missing.toArray(new String[0]));
        } else {
            chain.homeAppAsked();
            choosing = HomeApps.askForHome(this);
            // A player without that page: the chain has nothing left to do.
            if (!choosing) goOn(tapped);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] wanted, int[] results) {
        super.onRequestPermissionsResult(code, wanted, results);
        asking = false;
        interrupted = results.length == 0;
        if (interrupted) return;
        // Yes or no, both go on. The card that misses something says so and has the button for it.
        chain.asked(Arrays.asList(wanted));
        core().position().permissionChanged();
        explaining = permissions.explained(this, palette(), wanted, results, () -> {
            explaining = false;
            // With Android's settings open, onResume() goes on. It comes a moment after the tap.
            if (!isFinishing() && !isDestroyed()) after(LOOK_MS, () -> goOn(false));
        });
        // onResume() comes next.
    }

    /** Android's page stays open after the choice, so home comes back from here. */
    private void look(int more) {
        if (HomeApps.isDefault(this) && Reversing.now() != Reversing.State.YES) {
            chain.ended();
            HomeApps.openOwn(this);
        } else if (more > 0) {
            after(LOOK_MS, () -> look(more - 1));
        }
    }

    /** One thing waits at a time. @param r null to wait for nothing */
    private void after(long ms, Runnable r) {
        later.cancel();
        later = r == null ? Cancel.NONE : core().exec().later(ms, r);
    }
}
