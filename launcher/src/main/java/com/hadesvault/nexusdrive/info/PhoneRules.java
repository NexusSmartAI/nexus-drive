/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Which app of the player connects a phone by CarPlay or Android Auto. */
final class PhoneRules {
    /** Only apps whose package name we are sure about: ZLINK, AutoKit and Headunit Reloaded. The first one found counts. */
    static final List<String> KNOWN = Collections.unmodifiableList(Arrays.asList("com.zjinnova.zlink",
            "cn.manstep.phonemirrorBox", "gb.xxy.hr"));

    private PhoneRules() {
    }

    /** The screen that a known and installed app offers for its icon, or null. */
    static ComponentName known(PackageManager pm) {
        for (String name : KNOWN) {
            Intent start = pm.getLaunchIntentForPackage(name);
            if (start != null && start.getComponent() != null) return start.getComponent();
        }
        return null;
    }

    /** How well an app looks like one that connects a phone. Only a suggestion for the list; the user chooses. */
    static int score(String label, String packageName) {
        String name = label == null ? "" : label.toLowerCase(Locale.ROOT);
        String pack = packageName == null ? "" : packageName.toLowerCase(Locale.ROOT);
        int score = KNOWN.contains(packageName) ? 20 : 0;
        for (String word : new String[]{"carplay", "android auto", "zlink", "autokit", "hicar", "phone link", "phonelink",
                "carlink", "headunit"}) {
            if (name.contains(word)) score += 10;
            if (pack.contains(word)) score += 6;
        }
        return score;
    }
}
