/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SettingsGroupsTest {
    private static SettingsSection section(String id) {
        return new SettingsSection() {
            @Override
            public String id() {
                return id;
            }

            @Override
            public int titleRes() {
                return 1;
            }

            @Override
            public int iconRes() {
                return 2;
            }

            @Override
            public int order() {
                return 0;
            }

            @Override
            public List<Row> rows(RowHost host) {
                return Collections.emptyList();
            }
        };
    }

    private static List<SettingsSection> sections(String... ids) {
        List<SettingsSection> out = new ArrayList<>();
        for (String id : ids) out.add(section(id));
        return out;
    }

    private static List<String> names(List<SettingsGroups.Group> groups) {
        List<String> out = new ArrayList<>();
        for (SettingsGroups.Group g : groups) {
            StringBuilder s = new StringBuilder(g.id).append(':');
            for (SettingsSection x : g.sections) s.append(' ').append(x.id());
            out.add(s.toString());
        }
        return out;
    }

    /** What a new package brings must never be lost because nobody has named it here. */
    @Test
    public void everySectionIsInOneGroup() {
        assertEquals("[other: other, general: general look, radar: radar, map: map weather, camera: camera phone, obd: obd, "
                        + "widgets: widgets media, internet: internet, privacy: privacy, about: about]",
                names(SettingsGroups.of(sections("general", "look", "widgets", "internet", "map", "weather", "camera", "phone",
                        "media", "radar", "obd", "other", "privacy", "about"))).toString());
    }

    @Test
    public void aMissingSectionLeavesNoEmptyGroup() {
        List<SettingsGroups.Group> groups = SettingsGroups.of(sections("weather", "about"));
        assertEquals("[map: weather, about: about]", names(groups).toString());
        assertEquals("map", SettingsGroups.holding(groups, "weather").id);
        assertNull(SettingsGroups.holding(groups, "radar"));
        assertNull(SettingsGroups.holding(groups, null));
    }
}
