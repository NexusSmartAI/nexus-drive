/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.WidgetState;
import com.hadesvault.radar.client.RadarContract;
import com.hadesvault.radar.client.RadarPanel;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RadarSignTest {
    private static final int[] STATES = {RadarContract.STATE_NOT_APPROVED, RadarContract.STATE_STOPPED,
            RadarContract.STATE_LIVE, RadarContract.STATE_NO_PICTURE, RadarContract.STATE_CLOSED,
            RadarPanel.STATE_CONNECTING, RadarPanel.STATE_NOT_INSTALLED};

    @Test
    public void eachStateHasItsSign() {
        RadarSign[] wanted = {RadarSign.NOT_APPROVED, RadarSign.STOPPED, RadarSign.LIVE, RadarSign.NO_PICTURE,
                RadarSign.CLOSED, RadarSign.CONNECTING, RadarSign.UNAVAILABLE};
        for (int i = 0; i < STATES.length; i++) assertEquals(wanted[i], RadarSign.of(STATES[i], true));
    }

    @Test
    public void withoutRadarItIsMissingInEveryState() {
        for (int state : STATES) assertEquals(RadarSign.MISSING, RadarSign.of(state, false));
    }

    @Test
    public void aStateOfANewerRadarIsNeverTakenForAPicture() {
        for (int state : new int[]{-1, 5, 6, 99, 102, Integer.MAX_VALUE}) {
            assertEquals(RadarSign.UNAVAILABLE, RadarSign.of(state, true));
        }
    }

    @Test
    public void onlyLiveCountsAsOkAndOnlyRadarsOwnPictureIsUncovered() {
        for (RadarSign s : RadarSign.values()) {
            assertEquals(s.name(), s == RadarSign.LIVE, s.status == WidgetState.Status.OK);
            assertEquals(s.name(), s == RadarSign.LIVE || s == RadarSign.NO_PICTURE, s.link == RadarSign.Link.PICTURE);
        }
    }

    /** Nothing may run on while the user has to act first; but Radar may start by itself after home. */
    @Test
    public void theConnectionEndsWhenOnlyTheUserCanGoOn() {
        assertEquals(RadarSign.Link.END, RadarSign.MISSING.link);
        assertEquals(RadarSign.Link.END, RadarSign.DISABLED.link);
        assertEquals(RadarSign.Link.END, RadarSign.NOT_APPROVED.link);
        assertEquals(RadarSign.Link.END, RadarSign.UNAVAILABLE.link);
        assertEquals(RadarSign.Link.COVERED, RadarSign.STOPPED.link);
        assertEquals(RadarSign.Link.COVERED, RadarSign.CLOSED.link);
    }

    @Test
    public void eachMessageLeadsToTheNextStep() {
        for (RadarSign s : RadarSign.values()) {
            RadarSign.Tap wanted = s == RadarSign.MISSING ? RadarSign.Tap.GET
                    : s == RadarSign.DISABLED ? RadarSign.Tap.ENABLE
                    : s == RadarSign.STOPPED ? RadarSign.Tap.START
                    : s == RadarSign.NOT_APPROVED ? RadarSign.Tap.APPROVE : RadarSign.Tap.OPEN;
            assertEquals(s.name(), wanted, s.tap);
            assertNotEquals(s.name(), 0, s.text);
            // A message without a connection is a dead end without a button.
            if (s.link == RadarSign.Link.END) assertNotEquals(s.name(), 0, s.button);
        }
    }

    @Test
    public void codesFitIntoTheDiagnostics() {
        for (RadarSign s : RadarSign.values()) assertEquals(s.code, WidgetState.of(s.status, s.code).code);
    }

    /** "No alert" must never sound like "safe". */
    @Test
    public void noTextOfTheCardPromisesSafety() throws IOException {
        Path file = Paths.get("src/main/res/values/strings_info.xml");
        if (!Files.exists(file)) file = Paths.get("launcher").resolve(file);
        String xml = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("name=\"info_radar_[a-z_]+\">([^<]*)<").matcher(xml);
        int found = 0;
        while (m.find()) {
            found++;
            assertFalse(m.group(1), Pattern.compile("(?i)\\b(safe|safer|safety|clear|free|protects?)\\b")
                    .matcher(m.group(1)).find());
        }
        assertTrue(found >= RadarSign.values().length);
    }
}
