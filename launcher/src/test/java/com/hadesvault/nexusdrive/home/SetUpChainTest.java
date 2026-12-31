/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.MemoryStore;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.home.SetUpChain.Step;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SetUpChainTest {
    private static final List<String> NONE = Collections.emptyList();
    private static final List<String> FILES = Collections.singletonList("files");
    private static final List<String> ALL = Arrays.asList("coarse", "fine", "files");

    private final MemoryStore store = new MemoryStore();

    /** A new one each time: what counts is only what is stored, as after the end of the process. */
    private SetUpChain chain() {
        return new SetUpChain(new Settings(store));
    }

    @Test
    public void aNewInstallationNeedsOneTap() {
        assertTrue(chain().offer(ALL, false));
        assertEquals(Step.TAP, chain().next(ALL, false));
        assertFalse(chain().radarWaits(ALL));
        chain().agreed();
        assertEquals(Step.PERMISSIONS, chain().next(ALL, false));
        assertFalse("Radar starts after the answers", chain().radarWaits(ALL));
        chain().asked(ALL);
        assertTrue(chain().radarWaits(NONE));
        assertEquals(Step.HOME_APP, chain().next(NONE, false));
        chain().homeAppAsked();
        assertEquals(Step.END, chain().next(NONE, true));
        chain().ended();
        assertFalse(chain().offer(NONE, true));
        assertTrue("until Radar has saved it", chain().radarWaits(NONE));
        chain().radarHeard();
        assertFalse(chain().radarWaits(NONE));
        assertFalse(chain().open(NONE));
    }

    /** From an older version: the position is allowed and home is chosen. */
    @Test
    public void anUpdateDoesOnlyWhatIsMissing() {
        store.put("home.first_run_done", "1");
        assertTrue(chain().offer(FILES, true));
        chain().agreed();
        assertEquals(Step.PERMISSIONS, chain().next(FILES, true));
        chain().asked(FILES);
        assertEquals(Step.END, chain().next(NONE, true));

        store.values.clear();
        assertTrue("the notice about Radar is new", chain().offer(NONE, true));
        chain().agreed();
        assertTrue(chain().radarWaits(NONE));
        assertEquals("nothing for Android to ask", Step.END, chain().next(NONE, true));
    }

    @Test
    public void theNextUpdateAsksOnlyForSomethingNew() {
        chain().agreed();
        chain().asked(ALL);
        chain().ended();
        assertFalse(chain().offer(NONE, true));
        assertFalse("refused is refused", chain().offer(FILES, true));
        assertFalse("another home app was chosen later", chain().offer(NONE, false));
        List<String> more = Arrays.asList("files", "near");
        assertTrue(chain().offer(more, true));
        assertEquals("with a tap", Step.TAP, chain().next(more, true));
        chain().agreed();
        assertEquals(Step.PERMISSIONS, chain().next(more, true));
        store.put("home.set_up_agreed", "0");
        store.put("home.set_up_running", "0");
        assertTrue("a new notice", chain().offer(NONE, true));
    }

    @Test
    public void aRefusedPermissionDoesNotStopTheRest() {
        chain().agreed();
        chain().asked(ALL);
        assertEquals(Step.HOME_APP, chain().next(ALL, false));
        assertTrue("Radar hears of the notice all the same", chain().radarWaits(ALL));
        chain().homeAppAsked();
        assertEquals("not chosen, not asked again", Step.END, chain().next(ALL, false));
        assertFalse(chain().offer(ALL, false));
        assertFalse(chain().running());
        assertTrue("it can be finished in the settings", chain().open(ALL));
    }

    /** The player went to sleep, the page was left or the process ended: no second tap. */
    @Test
    public void goesOnWhereItWasInterrupted() {
        chain().agreed();
        for (int i = 0; i < 20; i++) assertTrue(chain().offer(ALL, false));
        assertEquals(Step.PERMISSIONS, chain().next(ALL, false));
        assertEquals("some were given in between", Step.PERMISSIONS, chain().next(FILES, false));
        chain().asked(FILES);
        assertTrue(chain().offer(NONE, false));
        assertEquals(Step.HOME_APP, chain().next(NONE, false));
        chain().homeAppAsked();
        assertFalse("chosen or not, home shows no page any more", chain().offer(NONE, false));
        assertFalse(chain().running());
    }

    @Test
    public void skipAcceptsNothingAndIsFinal() {
        chain().offer(ALL, false);
        chain().skipped(ALL);
        assertFalse(chain().offer(ALL, false));
        assertFalse("the notice was not accepted", chain().radarWaits(ALL));
        assertTrue(chain().open(NONE));
        chain().again();
        assertEquals(Step.TAP, chain().next(ALL, false));
        chain().agreed();
        assertEquals("by hand it asks once more", Step.PERMISSIONS, chain().next(ALL, false));
    }

    /** The user has stopped Radar. Looking at the page once more does not start it. */
    @Test
    public void openedAgainAndSkippedRadarIsLeftAlone() {
        chain().agreed();
        chain().asked(FILES);
        chain().ended();
        chain().radarHeard();
        chain().again();
        assertFalse(chain().radarWaits(FILES));
        chain().skipped(FILES);
        assertFalse(chain().radarWaits(FILES));
        chain().again();
        chain().agreed();
        chain().asked(FILES);
        assertTrue("agreed once more", chain().radarWaits(FILES));
    }

    @Test
    public void aPageThatNobodyAnswersDoesNotComeForEver() {
        for (int i = 0; i < SetUpChain.MOST_OFFERS; i++) assertTrue(chain().offer(ALL, false));
        assertFalse(chain().offer(ALL, false));
        assertTrue(chain().open(ALL));
        assertEquals("opened by hand it still works", Step.TAP, chain().next(ALL, false));
    }
}
