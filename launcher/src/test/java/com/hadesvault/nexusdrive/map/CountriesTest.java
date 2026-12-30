/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;

public class CountriesTest {
    private static Countries table() throws IOException {
        for (String start : new String[]{"..", "."}) {
            Path p = Paths.get(start, "launcher/src/main/res/raw/map_countries.txt");
            if (!Files.exists(p)) continue;
            try (Reader in = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                return Countries.read(in);
            }
        }
        throw new AssertionError("no table");
    }

    static Country country(String name) throws IOException {
        for (Country c : table().all) if (c.name.equals(name)) return c;
        throw new AssertionError(name);
    }

    /** Towns that are not in the table themselves. */
    @Test
    public void townsLieInTheirCountry() throws IOException {
        Countries t = table();
        Object[][] towns = {{"Germany", 49.45, 11.08}, {"Germany", 51.96, 7.63}, {"France", 47.32, 5.04},
                {"Switzerland", 47.05, 8.31}, {"Austria", 47.27, 11.0}, {"Italy", 44.49, 11.34},
                {"Poland", 51.76, 19.46}, {"Netherlands", 52.09, 5.12}, {"Belgium", 51.05, 3.72},
                {"Sri Lanka", 8.31, 80.40}, {"Sri Lanka", 6.68, 80.40}, {"India", 21.15, 79.09},
                {"India", 9.93, 78.12}, {"Bangladesh", 24.37, 88.60}, {"Nepal", 27.02, 84.88},
                {"Japan", 34.97, 138.38}, {"South Korea", 36.35, 127.38}, {"Thailand", 14.97, 102.10},
                {"Malaysia", 4.60, 101.08}, {"Vietnam", 12.24, 109.19}, {"China", 36.07, 120.38},
                {"Russia", 56.33, 44.0}, {"Ukraine", 49.59, 34.55}, {"Turkey", 37.87, 32.49}, {"Iran", 34.64, 50.88},
                {"Egypt", 26.56, 31.69}, {"Kenya", -0.30, 36.07}, {"South Africa", -28.74, 24.76},
                {"Nigeria", 7.73, 8.52}, {"United States", 38.63, -90.20}, {"United States", 35.23, -80.84},
                {"Canada", 52.13, -106.67}, {"Mexico", 21.12, -101.68}, {"Brazil", -19.92, -43.94},
                {"Argentina", -26.81, -65.22}, {"Chile", -38.74, -72.59}, {"Peru", -9.53, -77.53},
                {"Australia", -35.28, 149.13}, {"New Zealand", -45.87, 170.50}, {"Spain", 41.65, -0.88},
                {"Portugal", 40.21, -8.43}, {"Ireland", 52.66, -8.63}, {"United Kingdom", 52.63, 1.30},
                {"Norway", 58.97, 5.73}, {"Sweden", 58.41, 15.62}, {"Finland", 62.24, 25.75}, {"Greece", 39.36, 22.94},
                {"Saudi Arabia", 27.52, 41.69}, {"Pakistan", 30.16, 71.52}, {"Indonesia", -6.97, 110.42}};
        for (Object[] town : towns) {
            Countries.Guess g = t.at((double) town[1], (double) town[2]);
            assertEquals(Arrays.toString(town), town[0], g == null ? null : g.best.name);
        }
    }

    @Test
    public void nearABorderTheAnswerIsNotClear() throws IOException {
        // On a bridge between two towns of the table.
        assertFalse(table().at(48.573, 7.80).clear);
        assertTrue(table().at(7.5, 80.6).clear);
        assertNull("in the middle of the ocean", table().at(-40, -120));
    }

    @Test
    public void sideOfTheRoad() throws IOException {
        assertTrue(country("Sri Lanka").drivesLeft);
        assertTrue(country("Japan").drivesLeft);
        assertFalse(country("Germany").drivesLeft);
    }

    /** A wrong figure in the table would put a town outside its own country. */
    @Test
    public void theTableHoldsTogether() throws IOException {
        Countries t = table();
        assertTrue(t.all.size() > 170);
        for (Country c : t.all) {
            MapCatalog.url(c.folder);
            assertTrue(c.name, c.townsInside());
        }
    }

    @Test
    public void findsItsMapOnThePage() throws IOException {
        assertEquals(Collections.singletonList("sri-lanka.map"),
                country("Sri Lanka").pick(Arrays.asList("india/", "india.map", "sri-lanka.map")));
        assertEquals("the whole country before its parts", Arrays.asList("france.map", "france/"),
                country("France").pick(Arrays.asList("france/", "germany/", "france.map")));
        assertEquals(Collections.singletonList("malaysia-singapore-brunei.map"),
                country("Singapore").pick(Arrays.asList("malaysia-singapore-brunei.map", "japan.map")));
        assertEquals("not Guinea-Bissau", Collections.singletonList("guinea.map"),
                country("Guinea").pick(Arrays.asList("guinea-bissau.map", "guinea.map")));
        assertEquals("not Nigeria", Collections.emptyList(), country("Niger").pick(Arrays.asList("nigeria.map")));
        assertEquals(2, country("Russia").pick(Arrays.asList("ural-fed-district.map", "x/", "volga.map")).size());
    }

    @Test
    public void ownsItsMaps() throws IOException {
        Country de = country("Germany");
        assertTrue(de.owns("europe/germany/berlin.map"));
        assertTrue(de.isPart("europe/germany/berlin.map"));
        assertFalse(de.isPart("europe/germany.map"));
        assertFalse(de.owns("europe/france.map"));
        assertFalse(de.owns("asia/germany.map"));
        assertTrue(country("Russia").isPart("russia/volga.map"));
    }
}
