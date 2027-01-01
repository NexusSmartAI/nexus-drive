/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Settings;

import java.util.List;

/** Which app connects the phone, for the key in the rail. The card of the phone asks the same two. */
public final class PhoneApps {
    private PhoneApps() {
    }

    /** Component name of the app that the user has chosen, or "". */
    public static String chosen(Settings settings) {
        return settings.get(InfoKeys.PHONE_APP);
    }

    /** Package names, the best one first. */
    public static List<String> known() {
        return PhoneRules.KNOWN;
    }
}
