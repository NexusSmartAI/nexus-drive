/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.HashMap;
import java.util.Map;

/** Meanings of fault codes. In the resources each line is the code, a bar, and the text. */
final class CodeTexts {
    private CodeTexts() {
    }

    static Map<String, String> of(String[] lines) {
        Map<String, String> out = new HashMap<>(lines.length * 2);
        for (String line : lines) {
            int bar = line.indexOf('|');
            if (bar == 5) out.put(line.substring(0, 5), line.substring(6));
        }
        return out;
    }
}
