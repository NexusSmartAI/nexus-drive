/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.hadesvault.nexusdrive.info.PhoneApps;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PhoneKeyTest {
    private static final AppEntry MUSIC = app("a.music");
    private static final AppEntry LINK = app(PhoneApps.known().get(0));
    private static final AppEntry OTHER_LINK = app(PhoneApps.known().get(1));
    private static final List<AppEntry> NONE = Collections.emptyList();

    private static AppEntry app(String name) {
        return new AppEntry(name + "/" + name + ".Main", name, name, false);
    }

    private static AppEntry key(List<AppEntry> apps, List<AppEntry> favourites, String chosen) {
        return PhoneKey.app(apps, favourites, chosen, PhoneApps.known());
    }

    @Test
    public void noKeyWithoutAnApp() {
        assertNull(key(NONE, NONE, ""));
        assertNull(key(Collections.singletonList(MUSIC), NONE, ""));
        assertNull("the chosen one has been removed", key(Collections.singletonList(MUSIC), NONE, "gone/gone.Main"));
    }

    @Test
    public void theBestKnownAppCounts() {
        assertEquals(LINK, key(Arrays.asList(MUSIC, OTHER_LINK, LINK), NONE, ""));
        assertEquals(OTHER_LINK, key(Arrays.asList(MUSIC, OTHER_LINK), NONE, ""));
    }

    @Test
    public void theChoiceOfTheUserComesFirst() {
        assertEquals(OTHER_LINK, key(Arrays.asList(LINK, OTHER_LINK), NONE, OTHER_LINK.component));
        assertEquals("also an app that we do not know", MUSIC, key(Arrays.asList(LINK, MUSIC), NONE, MUSIC.component));
    }

    /** The card says then that an app has to be chosen, so the key must not open another one. */
    @Test
    public void aRemovedChoiceIsNotReplaced() {
        assertNull(key(Arrays.asList(LINK, MUSIC), NONE, "gone/gone.Main"));
    }

    @Test
    public void aFavouriteNeedsNoSecondKey() {
        assertNull(key(Arrays.asList(MUSIC, LINK), Arrays.asList(LINK, MUSIC), ""));
        assertEquals(LINK, key(Arrays.asList(MUSIC, LINK), Collections.singletonList(MUSIC), ""));
    }
}
