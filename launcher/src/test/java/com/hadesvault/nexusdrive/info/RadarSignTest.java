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
            RadarPanel.STATE_CONNECTING, RadarPanel.STATE_ENDED, RadarPanel.STATE_NOT_INSTALLED};

    @Test
    public void eachStateHasItsSign() {
        RadarSign[] wanted = {RadarSign.UNAVAILABLE, RadarSign.STOPPED, RadarSign.LIVE, RadarSign.NO_PICTURE,
                RadarSign.CLOSED, RadarSign.CONNECTING, RadarSign.ENDED, RadarSign.UNAVAILABLE};
        for (int i = 0; i < STATES.length; i++) assertEquals(wanted[i], RadarSign.of(STATES[i], RadarContract.SET_UP_DONE));
    }

    /** Only "stopped" is explained by it. A running Radar is never hidden behind it. */
    @Test
    public void nothingSetUpIsSaidOnlyWhileRadarIsStopped() {
        for (int state : STATES) {
            RadarSign without = RadarSign.of(state, RadarContract.SET_UP_DONE);
            boolean stopped = without == RadarSign.STOPPED;
            assertEquals(stopped ? RadarSign.NOT_SET_UP : without, RadarSign.of(state, RadarContract.SET_UP_NEEDED));
            assertEquals(stopped ? RadarSign.NOTICE : without, RadarSign.of(state, RadarContract.SET_UP_NOTICE));
            assertEquals("a newer Radar", without, RadarSign.of(state, 99));
        }
    }

    /** The notice comes first; a picture of another kind is never hidden. */
    @Test
    public void missingFilesAreSaidWithTheirOwnButton() {
        for (int state : STATES) {
            RadarSign with = RadarSign.of(state, RadarContract.SET_UP_DONE);
            boolean hides = with == RadarSign.STOPPED || with == RadarSign.NO_PICTURE;
            assertEquals(hides ? RadarSign.FILES : with, RadarSign.of(state, RadarContract.SET_UP_DONE, true));
        }
        assertEquals(RadarSign.NOTICE, RadarSign.of(RadarContract.STATE_STOPPED, RadarContract.SET_UP_NOTICE, true));
        assertEquals(RadarSign.Link.REST, RadarSign.FILES.link);
    }

    @Test
    public void aStateOfANewerRadarIsNeverTakenForAPicture() {
        for (int state : new int[]{-1, 5, 6, 99, 103, Integer.MAX_VALUE}) {
            assertEquals(RadarSign.UNAVAILABLE, RadarSign.of(state, RadarContract.SET_UP_DONE));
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
    public void theConnectionIsLetGoWhenOnlyTheUserCanGoOn() {
        assertEquals(RadarSign.Link.REST, RadarSign.OTHER_APP.link);
        assertEquals(RadarSign.Link.REST, RadarSign.NOT_SET_UP.link);
        assertEquals(RadarSign.Link.REST, RadarSign.NOTICE.link);
        assertEquals(RadarSign.Link.END, RadarSign.UNAVAILABLE.link);
        assertEquals(RadarSign.Link.COVERED, RadarSign.STOPPED.link);
        assertEquals(RadarSign.Link.COVERED, RadarSign.CLOSED.link);
        // The helper itself lets go and comes back.
        assertEquals(RadarSign.Link.COVERED, RadarSign.ENDED.link);
    }

    @Test
    public void eachMessageLeadsToTheNextStep() {
        for (RadarSign s : RadarSign.values()) {
            RadarSign.Tap wanted = s == RadarSign.OTHER_APP ? RadarSign.Tap.OTHER_APP
                    : s == RadarSign.NOT_SET_UP ? RadarSign.Tap.SET_UP
                    : s == RadarSign.FILES ? RadarSign.Tap.FILES
                    : s == RadarSign.STOPPED ? RadarSign.Tap.START : RadarSign.Tap.OPEN;
            assertEquals(s.name(), wanted, s.tap);
            assertNotEquals(s.name(), 0, s.text);
            // A message without a connection is a dead end without a button.
            if (s.link == RadarSign.Link.END || s.link == RadarSign.Link.REST) assertNotEquals(s.name(), 0, s.button);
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
