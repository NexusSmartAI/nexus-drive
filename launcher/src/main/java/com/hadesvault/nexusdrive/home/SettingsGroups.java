/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.SettingsSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The list below "More": related sections share one line. A section that is not named here gets a line of its own, at the top. */
final class SettingsGroups {
    static final class Group {
        final String id;
        final int titleRes;
        final int iconRes;
        final List<SettingsSection> sections = new ArrayList<>();

        private Group(String id, int titleRes, int iconRes) {
            this.id = id;
            this.titleRes = titleRes;
            this.iconRes = iconRes;
        }

        boolean holds(String section) {
            for (SettingsSection s : sections) if (s.id().equals(section)) return true;
            return false;
        }
    }

    private static final class Known {
        /** 0: the name of its first section. */
        final int titleRes;
        final int iconRes;
        final List<String> sections;

        Known(int titleRes, int iconRes, String... sections) {
            this.titleRes = titleRes;
            this.iconRes = iconRes;
            this.sections = Arrays.asList(sections);
        }
    }

    private static final List<Known> KNOWN = Arrays.asList(
            new Known(R.string.home_group_car, R.drawable.home_car, "general", "look"),
            new Known(0, 0, "radar"),
            new Known(0, 0, "map", "weather"),
            new Known(R.string.home_group_camera, 0, "camera", "phone"),
            new Known(R.string.home_group_adapter, 0, "obd"),
            new Known(0, 0, WidgetsSection.ID, "media"),
            new Known(R.string.home_tile_internet, 0, "internet"),
            new Known(0, 0, "privacy"),
            new Known(0, 0, "about"));

    private SettingsGroups() {
    }

    /** @param all in their order. Every one of them is in exactly one group. */
    static List<Group> of(List<SettingsSection> all) {
        List<Group> out = new ArrayList<>();
        for (SettingsSection s : all) {
            if (known(s.id())) continue;
            Group g = new Group(s.id(), s.titleRes(), s.iconRes());
            g.sections.add(s);
            out.add(g);
        }
        for (Known k : KNOWN) {
            Group g = null;
            for (String id : k.sections) {
                for (SettingsSection s : all) {
                    if (!s.id().equals(id)) continue;
                    if (g == null) {
                        g = new Group(k.sections.get(0), k.titleRes == 0 ? s.titleRes() : k.titleRes,
                                k.iconRes == 0 ? s.iconRes() : k.iconRes);
                    }
                    g.sections.add(s);
                }
            }
            if (g != null) out.add(g);
        }
        return out;
    }

    private static boolean known(String id) {
        for (Known k : KNOWN) if (k.sections.contains(id)) return true;
        return false;
    }

    /** The group with this section, or null. */
    static Group holding(List<Group> groups, String section) {
        for (Group g : groups) if (g.holds(section)) return g;
        return null;
    }
}
