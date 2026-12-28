/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PermissionQuestionTest {
    @Test
    public void permissionAnswers() {
        assertTrue(PermissionQuestion.granted(new int[]{0, 0}));
        assertFalse(PermissionQuestion.granted(new int[]{0, -1}));
        assertFalse(PermissionQuestion.granted(new int[0]));
        assertTrue(PermissionQuestion.blocked(false, 1, 50, false));
        assertFalse("answered by a person", PermissionQuestion.blocked(false, 1, 3000, false));
        assertFalse("Android will ask again", PermissionQuestion.blocked(false, 1, 50, true));
        assertFalse("cancelled question", PermissionQuestion.blocked(false, 0, 50, false));
        assertFalse(PermissionQuestion.blocked(true, 1, 50, false));
    }
}
