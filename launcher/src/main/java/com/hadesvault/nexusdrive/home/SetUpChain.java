/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Key;
import com.hadesvault.nexusdrive.core.Settings;

import java.util.ArrayList;
import java.util.List;

/**
 * What the one tap on the welcome page sets off, and what is remembered of it. After the tap nothing in our app asks again:
 * first Android's questions, all in one go, then the notice goes to Radar, then Android's choice of the home app. Each step is
 * noted before the next one, so that the chain goes on at the right place after the page was left, the player has slept or
 * the process has ended. A refused permission counts as asked. Free of Android.
 */
final class SetUpChain {
    /** Counts up when the notice about Radar on the page says something new that must be read. */
    static final long NOTICE = 1;
    /** So often the page comes by itself while nobody has answered it. Later it waits in Settings, General. */
    static final long MOST_OFFERS = 5;

    enum Step {
        /** The page waits for its one tap. */
        TAP,
        PERMISSIONS,
        HOME_APP,
        END
    }

    private final Settings s;

    SetUpChain(Settings settings) {
        s = settings;
    }

    /** The tap was made, and the chain has not come to its end. */
    boolean running() {
        return s.get(HomeKeys.SET_UP_RUNNING);
    }

    /**
     * @param missing the permissions that are not granted now
     * @param homeApp NexusDrive opens with the home key already
     */
    Step next(List<String> missing, boolean homeApp) {
        boolean permissions = !fresh(missing).isEmpty();
        if (!running()) {
            boolean notice = s.get(HomeKeys.SET_UP_AGREED) < NOTICE && s.get(HomeKeys.SET_UP_SKIPPED) < NOTICE;
            return notice || permissions ? Step.TAP : Step.END;
        }
        if (permissions) return Step.PERMISSIONS;
        return homeApp || s.get(HomeKeys.SET_UP_HOME_ASKED) ? Step.END : Step.HOME_APP;
    }

    /** For the home screen: whether the page should come now. Counts it. */
    boolean offer(List<String> missing, boolean homeApp) {
        Step next = next(missing, homeApp);
        if (next == Step.END) {
            ended();
            return false;
        }
        if (next != Step.TAP) return true;
        long offers = s.get(HomeKeys.SET_UP_OFFERS);
        if (offers >= MOST_OFFERS) return false;
        s.set(HomeKeys.SET_UP_OFFERS, offers + 1);
        return true;
    }

    /** The user has read the page and agrees. */
    void agreed() {
        s.set(HomeKeys.SET_UP_RUNNING, true);
        s.set(HomeKeys.SET_UP_AGREED, NOTICE);
        // Radar is told after each tap on this button, never because the page was only opened.
        s.reset(HomeKeys.SET_UP_RADAR);
        s.set(HomeKeys.SET_UP_OFFERS, 0L);
    }

    /** Nothing is agreed to, and the page does not come again before something new is needed. */
    void skipped(List<String> missing) {
        s.set(HomeKeys.SET_UP_SKIPPED, NOTICE);
        s.set(HomeKeys.SET_UP_OFFERS, 0L);
        asked(missing);
        ended();
    }

    /** Android has asked for these, whatever the answer was. */
    void asked(List<String> permissions) {
        List<String> all = new ArrayList<>(s.get(HomeKeys.SET_UP_ASKED));
        for (String p : permissions) if (!all.contains(p)) all.add(p);
        s.set(HomeKeys.SET_UP_ASKED, all);
    }

    /** Before Android's choice of the home app opens. */
    void homeAppAsked() {
        s.set(HomeKeys.SET_UP_HOME_ASKED, true);
    }

    void ended() {
        if (running()) s.set(HomeKeys.SET_UP_RUNNING, false);
    }

    /** The user opens the page again in the settings: whatever is missing is asked for once more. */
    void again() {
        for (Key<?> k : new Key<?>[]{HomeKeys.SET_UP_ASKED,
                HomeKeys.SET_UP_HOME_ASKED, HomeKeys.SET_UP_SKIPPED}) s.reset(k);
    }

    /** Something is still open that the page could do. */
    boolean open(List<String> missing) {
        return s.get(HomeKeys.SET_UP_AGREED) < NOTICE || !missing.isEmpty();
    }

    /** Radar does not know yet that its notice was read. Not before Android has asked, because Radar starts then. */
    boolean radarWaits(List<String> missing) {
        return s.get(HomeKeys.SET_UP_RADAR) < s.get(HomeKeys.SET_UP_AGREED)
                && !(running() && !fresh(missing).isEmpty());
    }

    /** Radar has saved it. */
    void radarHeard() {
        s.set(HomeKeys.SET_UP_RADAR, s.get(HomeKeys.SET_UP_AGREED));
    }

    private List<String> fresh(List<String> missing) {
        List<String> out = new ArrayList<>(missing);
        out.removeAll(s.get(HomeKeys.SET_UP_ASKED));
        return out;
    }
}
