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

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AppListTest {
    private static AppEntry app(String label, String pkg) {
        return new AppEntry(pkg + "/" + pkg + ".Main", pkg, label, false);
    }

    private static List<AppEntry> sorted(AppEntry... apps) {
        return AppSearch.sorted(Arrays.asList(apps), Locale.ENGLISH);
    }

    private static String labels(List<AppEntry> list) {
        List<String> out = new ArrayList<>();
        for (AppEntry a : list) out.add(a.label);
        return String.join(",", out);
    }

    private final List<AppEntry> apps = sorted(app("Radio", "a.radio"), app("camera", "a.cam"), app("Café Finder", "a.cafe"),
            app("Zoo", "a.zoo"), app("My Radio", "a.my"), app("Autoradio", "a.auto"));

    @Test
    public void labelsAreCleaned() {
        assertEquals("a.b", app(" \n\t ", "a.b").label);
        assertEquals("a.b", new AppEntry("c", "a.b", null, false).label);
        assertEquals("One Two", app("One\nTwo\u202E", "a.b").label);
        assertTrue(app("x".repeat(100000), "a.b").label.length() <= 80);
    }

    @Test
    public void sortingIgnoresCase() {
        assertEquals("Autoradio,Café Finder,camera,My Radio,Radio,Zoo", labels(apps));
    }

    @Test
    public void searchPutsTheBestMatchFirst() {
        assertEquals("Radio,My Radio,Autoradio", labels(AppSearch.find(apps, " RADIO ", Collections.emptyList())));
        assertEquals("Café Finder", labels(AppSearch.find(apps, "cafe", Collections.emptyList())));
        assertEquals("", labels(AppSearch.find(apps, "none", Collections.emptyList())));
        assertEquals(6, AppSearch.find(apps, "", Collections.emptyList()).size());
    }

    @Test
    public void hiddenAppsAreNotFound() {
        List<String> hidden = Collections.singletonList("a.radio/a.radio.Main");
        assertEquals("My Radio,Autoradio", labels(AppSearch.find(apps, "radio", hidden)));
    }

    @Test
    public void suggestionsComeFirstAndTheRestKeepsItsOrder() {
        List<AppEntry> out = AppSearch.suggested(apps, (label, pkg) ->
                label.equals("Zoo") ? 5 : label.equals("camera") ? 9 : -3);
        assertEquals("camera,Zoo,Autoradio,Café Finder,My Radio,Radio", labels(out));
        assertEquals(apps, AppSearch.suggested(apps, null));
    }

    @Test
    public void theDockSuggestsOneAppOfEachKind() {
        List<AppEntry> list = sorted(app("Headphones", "x.headphones"), app("Phone", "x.dial"), app("Maps", "x.maps"),
                app("Offline Maps", "x.offline"), app("Player", "com.car.btmusic"), app("Notes", "x.notes"));
        assertEquals("Phone,Maps,Player", labels(Favourites.suggest(list)));
        assertEquals("", labels(Favourites.suggest(Collections.emptyList())));
    }

    @Test
    public void ownCarDataIsSuggested() {
        AppEntry obd = new AppEntry("com.hadesvault.nexusdrive/com.hadesvault.nexusdrive.obd.ObdActivity",
                "com.hadesvault.nexusdrive", "Car data", false);
        assertEquals("Car data", labels(Favourites.suggest(sorted(app("Notes", "x.notes"), obd))));
    }

    @Test
    public void theFirstEditKeepsTheSuggestions() {
        Settings s = new Settings(new MemoryStore());
        assertTrue(Favourites.add(s, apps, "a.zoo/a.zoo.Main"));
        assertEquals("My Radio,Zoo", labels(Favourites.current(s, apps)));
        Favourites.move(s, apps, "a.zoo/a.zoo.Main", -1);
        assertEquals("Zoo,My Radio", labels(Favourites.current(s, apps)));
        Favourites.remove(s, apps, "a.my/a.my.Main");
        Favourites.remove(s, apps, "a.zoo/a.zoo.Main");
        assertEquals("", labels(Favourites.current(s, apps)));
    }

    @Test
    public void appsThatAreNotInstalledAreSkipped() {
        Settings s = new Settings(new MemoryStore());
        Favourites.save(s, Arrays.asList("gone/gone.Main", "a.zoo/a.zoo.Main", "a.zoo/a.zoo.Main"));
        assertEquals("Zoo", labels(Favourites.current(s, apps)));
    }

    @Test
    public void theDockHasALimit() {
        Settings s = new Settings(new MemoryStore());
        List<AppEntry> many = new ArrayList<>();
        for (int i = 0; i < Favourites.MAX + 1; i++) many.add(app("App " + (char) ('a' + i), "p" + i));
        for (int i = 0; i < Favourites.MAX; i++) assertTrue(Favourites.add(s, many, many.get(i).component));
        assertFalse(Favourites.add(s, many, many.get(Favourites.MAX).component));
        assertTrue(Favourites.add(s, many, many.get(0).component));
        assertEquals(Favourites.MAX, Favourites.current(s, many).size());
    }

    @Test
    public void movingStaysInsideTheList() {
        List<String> l = Arrays.asList("a", "b", "c");
        assertEquals(Arrays.asList("b", "a", "c"), Favourites.moved(l, 0, 1));
        assertEquals(l, Favourites.moved(l, 0, -1));
        assertEquals(l, Favourites.moved(l, 2, 1));
        assertEquals(l, Favourites.moved(l, -1, 1));
    }
}
