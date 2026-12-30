/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.WidgetState.Status;
import com.hadesvault.radar.client.RadarContract;
import com.hadesvault.radar.client.RadarPanel;

/**
 * What the Radar card says and does in each state of the built-in Radar.
 * No sentence here may sound as if the way were clear.
 */
enum RadarSign {
    /** The separate app is installed too. Two of them would take the cameras from each other. */
    OTHER_APP(Status.NEEDS_SETUP, "other_app", Link.REST, R.string.info_radar_other, R.string.info_radar_other_show,
            Tap.OTHER_APP),
    NOT_SET_UP(Status.NEEDS_SETUP, "not_set_up", Link.REST, R.string.info_radar_not_set_up, R.string.info_radar_set_up,
            Tap.SET_UP),
    /** Its pictures are chosen, but the owner has not read yet what Radar cannot do. Its pages show that first. */
    NOTICE(Status.NEEDS_SETUP, "notice", Link.REST, R.string.info_radar_notice, R.string.info_radar_read, Tap.OPEN),
    /** Beside a 360 app of the maker: its video may not be read, so Radar has nothing to look at. */
    FILES(Status.NEEDS_SETUP, "no_files", Link.REST, R.string.info_radar_files, R.string.info_allow, Tap.FILES),
    /** Radar may start by itself a moment after the home screen, so the connection stays for a while. */
    STOPPED(Status.NEEDS_SETUP, "stopped", Link.COVERED, R.string.info_radar_stopped, R.string.info_radar_start,
            Tap.START),
    CONNECTING(Status.WAITING, "connecting", Link.COVERED, R.string.info_radar_connecting, 0, Tap.OPEN),
    /** Its process has ended. The helper connects again with growing pauses. */
    ENDED(Status.WAITING, "ended", Link.COVERED, R.string.info_radar_ended, 0, Tap.OPEN),
    /** Radar has closed the panel; the helper asks again with growing pauses. */
    CLOSED(Status.ERROR, "closed", Link.COVERED, R.string.info_radar_closed, 0, Tap.OPEN),
    /** The panel cannot be reached. */
    UNAVAILABLE(Status.ERROR, "no_panel", Link.END, R.string.info_radar_unavailable, R.string.info_radar_open,
            Tap.OPEN),
    /** Radar draws the reason itself. When it hangs, the helper hides the picture and this text shows. */
    NO_PICTURE(Status.WAITING, "no_picture", Link.PICTURE, R.string.info_radar_no_picture, 0, Tap.OPEN),
    LIVE(Status.OK, "live", Link.PICTURE, R.string.info_radar_no_picture, 0, Tap.OPEN);

    /** What becomes of the connection to Radar and of its picture. */
    enum Link {
        /** Let everything go. Only the user can go on, or Radar says that it runs. */
        REST,
        /** Let everything go. The card looks again by itself, with growing pauses. */
        END,
        /** Stay connected, with the sentence over the picture. */
        COVERED,
        /** The picture is free; the sentence stands behind it. */
        PICTURE
    }

    enum Tap {
        /** The live page of Radar. */
        OPEN,
        /** Starts Radar; the live page when something is missing for that. */
        START,
        /** The cameras of Radar. */
        SET_UP,
        /** Android's question about the files. */
        FILES,
        /** Android's page about the separate app. */
        OTHER_APP
    }

    final Status status;
    final String code;
    final Link link;
    final int text;
    /** 0 for none; a tap on the card then opens Radar. */
    final int button;
    final Tap tap;

    RadarSign(Status status, String code, Link link, int text, int button, Tap tap) {
        this.status = status;
        this.code = code;
        this.link = link;
        this.text = text;
        this.button = button;
        this.tap = tap;
    }

    /**
     * @param state a STATE_ value of RadarContract or RadarPanel
     * @param setUp the last SET_UP_ value of RadarContract; it only explains why Radar is stopped
     */
    static RadarSign of(int state, int setUp) {
        return of(state, setUp, false);
    }

    /** @param noFiles Radar reads the video of a 360 app here, and may not */
    static RadarSign of(int state, int setUp, boolean noFiles) {
        RadarSign s = plain(state, setUp);
        return noFiles && (s == STOPPED || s == NO_PICTURE) ? FILES : s;
    }

    private static RadarSign plain(int state, int setUp) {
        switch (state) {
            case RadarContract.STATE_STOPPED:
                return setUp == RadarContract.SET_UP_NEEDED ? NOT_SET_UP
                        : setUp == RadarContract.SET_UP_NOTICE ? NOTICE : STOPPED;
            case RadarContract.STATE_LIVE:
                return LIVE;
            case RadarContract.STATE_NO_PICTURE:
                return NO_PICTURE;
            case RadarContract.STATE_CLOSED:
                return CLOSED;
            case RadarPanel.STATE_CONNECTING:
                return CONNECTING;
            case RadarPanel.STATE_ENDED:
                return ENDED;
            default:
                // Not possible with the built-in Radar, or a state that we do not know.
                return UNAVAILABLE;
        }
    }
}
