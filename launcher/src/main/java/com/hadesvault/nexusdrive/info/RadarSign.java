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
 * What the Radar card says and does in each state of NexusRadar.
 * No sentence here may sound as if the way were clear.
 */
enum RadarSign {
    MISSING(Status.NEEDS_SETUP, "not_installed", Link.END, R.string.info_radar_missing, R.string.info_radar_get,
            Tap.GET),
    DISABLED(Status.NEEDS_SETUP, "disabled", Link.END, R.string.info_radar_disabled, R.string.info_open_settings,
            Tap.ENABLE),
    NOT_APPROVED(Status.NEEDS_SETUP, "not_approved", Link.END, R.string.info_radar_approve, R.string.info_allow,
            Tap.APPROVE),
    /** Radar is there, but its panel cannot be reached. */
    UNAVAILABLE(Status.ERROR, "no_panel", Link.END, R.string.info_radar_unavailable, R.string.info_radar_open,
            Tap.OPEN),
    /** The connection stays, because Radar may start by itself a moment after the home screen. */
    STOPPED(Status.NEEDS_SETUP, "stopped", Link.COVERED, R.string.info_radar_stopped, R.string.info_radar_start,
            Tap.START),
    CONNECTING(Status.WAITING, "connecting", Link.COVERED, R.string.info_radar_connecting, 0, Tap.OPEN),
    /** Radar has closed the panel; the helper asks again with growing pauses. */
    CLOSED(Status.ERROR, "closed", Link.COVERED, R.string.info_radar_closed, 0, Tap.OPEN),
    /** Radar draws the reason itself. When it hangs, the helper hides the picture and this text shows. */
    NO_PICTURE(Status.WAITING, "no_picture", Link.PICTURE, R.string.info_radar_no_picture, 0, Tap.OPEN),
    LIVE(Status.OK, "live", Link.PICTURE, R.string.info_radar_no_picture, 0, Tap.OPEN);

    /** What becomes of the connection to Radar and of its picture. */
    enum Link {
        /** Let everything go. The card looks again by itself, with growing pauses. */
        END,
        /** Stay connected, with the sentence over the picture. */
        COVERED,
        /** The picture is free; the sentence stands behind it. */
        PICTURE
    }

    enum Tap {
        OPEN,
        /** Starts Radar if its owner has allowed that there, else opens it. */
        START,
        APPROVE,
        /** To the page with the app file. */
        GET,
        /** To Android's page about Radar. */
        ENABLE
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
     * @param state     a STATE_ value of RadarContract or RadarPanel; a newer Radar may send others
     * @param installed whether Radar is installed and enabled at this moment
     */
    static RadarSign of(int state, boolean installed) {
        if (!installed) return MISSING;
        switch (state) {
            case RadarContract.STATE_NOT_APPROVED:
                return NOT_APPROVED;
            case RadarContract.STATE_STOPPED:
                return STOPPED;
            case RadarContract.STATE_LIVE:
                return LIVE;
            case RadarContract.STATE_NO_PICTURE:
                return NO_PICTURE;
            case RadarContract.STATE_CLOSED:
                return CLOSED;
            case RadarPanel.STATE_CONNECTING:
                return CONNECTING;
            default:
                // STATE_NOT_INSTALLED while it is installed, or a state that we do not know.
                return UNAVAILABLE;
        }
    }
}
