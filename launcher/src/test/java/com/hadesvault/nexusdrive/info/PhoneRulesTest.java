/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PhoneRulesTest {
    @Test
    public void aKnownAppComesFirst() {
        int zlink = PhoneRules.score("ZLINK5", "com.zjinnova.zlink");
        assertTrue(zlink > PhoneRules.score("CarPlay help", "org.example.carplay"));
        assertTrue(PhoneRules.score("Some name", "cn.manstep.phonemirrorBox") > 0);
    }

    @Test
    public void otherAppsAreNotSuggested() {
        assertEquals(0, PhoneRules.score("Phone", "com.android.dialer"));
        assertEquals(0, PhoneRules.score("Radio", "com.example.radio"));
        assertEquals(0, PhoneRules.score(null, null));
    }
}
