/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AutoRulesTest {
    private static final String LANKA = "asia/sri-lanka.map";

    private static AutoRules.Facts facts() throws IOException {
        AutoRules.Facts f = new AutoRules.Facts();
        f.auto = true;
        f.source = MapKeys.Source.NONE;
        f.region = "";
        f.guess = new Countries.Guess(CountriesTest.country("Sri Lanka"), null, true);
        f.here = new ArrayList<>();
        f.notWanted = "";
        f.internet = true;
        return f;
    }

    private static void check(AutoRules.Act act, AutoRules.Phase phase, AutoRules.Facts f) {
        AutoRules r = AutoRules.of(f);
        assertEquals(act, r.act);
        assertEquals(phase, r.phase);
    }

    @Test
    public void fromNothingToTheMap() throws IOException {
        AutoRules.Facts f = facts();
        check(AutoRules.Act.FIND, AutoRules.Phase.LOOKING, f);
        f.internet = false;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.INTERNET, f);
        f.auto = false;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.OFF, f);
        f = facts();
        f.pending = new PendingMap(LANKA, 5, false);
        check(AutoRules.Act.RESUME, AutoRules.Phase.LOADING, f);
        f.notWanted = LANKA;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.STOPPED, f);
        f = facts();
        f.here.add(new AutoRules.Here(LANKA, 0.9));
        check(AutoRules.Act.USE, AutoRules.Phase.DONE, f);
        f.source = MapKeys.Source.DOWNLOADED;
        f.region = LANKA;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.DONE, f);
    }

    /** Home may be seen only for a moment on each drive. */
    @Test
    public void untilTheMapIsThereItGoesOnBehindOtherApps() {
        for (AutoRules.Phase p : AutoRules.Phase.values()) {
            boolean open = "PLACE INTERNET LOOKING LOADING LATER".contains(p.name());
            assertEquals(p.name(), open, AutoRules.goesOn(p));
        }
    }

    @Test
    public void aFileThatCannotBeUsedIsNotLoadedAgain() {
        for (String again : new String[]{"transfer", "busy", "no_space"}) assertFalse(AutoRules.unreadable(again));
        for (String never : new String[]{"bad_version", "wrong_size", "not_a_map"}) assertTrue(AutoRules.unreadable(never));
        String mark = new PendingMap(LANKA, 5, false).mark();
        assertEquals("also when the user had chosen it", mark, new PendingMap(LANKA, 5, true).mark());
        assertFalse("a new file", mark.equals(new PendingMap(LANKA, 6, false).mark()));
    }

    @Test
    public void whatTheUserWantsCountsMore() throws IOException {
        AutoRules.Facts f = facts();
        f.source = MapKeys.Source.PICKED;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.OWN_MAP, f);
        f.pending = new PendingMap("europe/austria.map", 5, true);
        f.auto = false;
        check(AutoRules.Act.RESUME, AutoRules.Phase.LOADING, f);
        f = facts();
        f.notWanted = LANKA;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.STOPPED, f);
    }

    @Test
    public void withoutAKnownPlaceOnlyAChosenMapGoesOn() throws IOException {
        AutoRules.Facts f = facts();
        f.guess = null;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.PLACE, f);
        f.pending = new PendingMap(LANKA, 5, false);
        check(AutoRules.Act.NOTHING, AutoRules.Phase.PLACE, f);
    }

    @Test
    public void nearABorderItWaitsForAWhile() throws IOException {
        AutoRules.Facts f = facts();
        f.guess = new Countries.Guess(CountriesTest.country("Germany"), CountriesTest.country("France"), false);
        f.unclear = 1;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.PLACE, f);
        f.unclear = AutoRules.UNCLEAR_MOST;
        check(AutoRules.Act.FIND, AutoRules.Phase.LOOKING, f);
        // The map of the neighbour that is in use stays.
        f.unclear = 1;
        f.source = MapKeys.Source.DOWNLOADED;
        f.region = "europe/france.map";
        f.here.add(new AutoRules.Here(f.region, 0.9));
        f.here.add(new AutoRules.Here("europe/germany/bw.map", 0.85));
        check(AutoRules.Act.NOTHING, AutoRules.Phase.DONE, f);
    }

    @Test
    public void ofACountryInPartsTheNextPartComes() throws IOException {
        AutoRules.Facts f = facts();
        f.guess = new Countries.Guess(CountriesTest.country("Germany"), null, true);
        f.source = MapKeys.Source.DOWNLOADED;
        f.region = "europe/germany/bayern.map";
        f.here.add(new AutoRules.Here(f.region, 0.5));
        check(AutoRules.Act.NOTHING, AutoRules.Phase.DONE, f);
        f.here.set(0, new AutoRules.Here(f.region, 0.95));
        check(AutoRules.Act.FIND, AutoRules.Phase.LOOKING, f);
        f.internet = false;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.DONE, f);
        f.internet = true;
        f.asked = true;
        check(AutoRules.Act.NOTHING, AutoRules.Phase.DONE, f);
        f.here.add(new AutoRules.Here("europe/germany/hessen.map", 0.2));
        assertEquals("europe/germany/hessen.map", AutoRules.of(f).path);
    }

    @Test
    public void aPlaceIsSureAfterAWhile() {
        SurePlace p = new SurePlace();
        for (int i = 0; i < 10; i++) assertFalse(p.add(7, 80 + i * 1e-4, 10, i * 1000L));
        assertTrue(p.add(7, 80.001, 10, 10_000));
        assertFalse("a jump of 100 km", p.add(8, 80, 10, 11_000));
        for (int i = 0; i < 20; i++) assertFalse("not accurate", p.add(8, 80, 400, 12_000 + i * 1000));
        p.reset();
        for (int i = 0; i < 20; i++) assertFalse(p.add(8, 80, Float.NaN, 40_000 + i * 1000));
    }

    @Test
    public void theNoteSurvivesAndADamagedOneDoesNot() {
        PendingMap m = PendingMap.parse(new PendingMap(LANKA, 77, true).text());
        assertEquals(LANKA, m.path);
        assertEquals(77, m.size);
        assertTrue(m.byHand);
        assertNull(PendingMap.parse(""));
        assertNull(PendingMap.parse(LANKA + "\n7"));
        assertNull(PendingMap.parse("../x.map\n7\nauto\n"));
        assertNull(PendingMap.parse("asia/\n7\nauto\n"));
    }

    private static MapShelf.Item item(String path, boolean hand, long mb, long used) {
        return MapShelf.item(new File(MapShelf.name(path, hand)) {
            @Override
            public long length() {
                return mb;
            }

            @Override
            public long lastModified() {
                return used;
            }
        });
    }

    @Test
    public void onlyWhatCameByItselfMakesRoom() {
        List<MapShelf.Item> all = new ArrayList<>();
        all.add(item("asia/japan.map", true, 400, 1));
        all.add(item("asia/nepal.map", false, 300, 5));
        all.add(item("asia/india.map", false, 300, 2));
        all.add(item("asia/bhutan.map", false, 300, 3));
        assertEquals("asia/japan.map", all.get(0).path);
        assertTrue(all.get(0).byHand);
        List<MapShelf.Item> gone = MapShelf.tooMany(all, "asia/india.map", 200, 1300);
        assertEquals(1, gone.size());
        assertEquals("the longest unused that is not in use", "asia/bhutan.map", gone.get(0).path);
        assertEquals(Collections.emptyList(), MapShelf.tooMany(all, "", 0, 1300));
        assertEquals("never the chosen one", 3, MapShelf.tooMany(all, "", 5000, 1300).size());
        assertNull(MapShelf.item(new File("own.map")));
        assertNull(MapShelf.item(new File("auto+..+x.map")));
    }

    @Test
    public void aTransferGivesWay() throws IOException {
        long[] now = {0};
        boolean[] back = {false};
        int[] late = {0};
        Gentle g = new Gentle(new Gentle.Clock() {
            @Override
            public long now() {
                return now[0];
            }

            @Override
            public void sleep(long ms) {
                now[0] += ms + late[0];
            }
        }, () -> back[0]);
        for (int i = 0; i < 100; i++) g.block();
        assertTrue("fast when nothing else happens", now[0] <= 1000);
        late[0] = 80;
        for (int i = 0; i < 20; i++) g.block();
        long before = now[0];
        for (int i = 0; i < 10; i++) g.block();
        assertTrue("a busy player", now[0] - before >= 2000);
        back[0] = true;
        assertThrows(IOException.class, () -> {
            for (int i = 0; i < 10; i++) g.block();
        });
    }
}
