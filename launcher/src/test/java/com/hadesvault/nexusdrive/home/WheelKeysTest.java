/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The buttons of the steering wheel belong to the player and to the app that plays. */
public class WheelKeysTest {
    @Test
    public void homeTakesNoKeyAway() throws IOException {
        Path sources = Paths.get("src/main/java");
        if (!Files.exists(sources)) sources = Paths.get("launcher/src/main/java");
        try (Stream<Path> files = Files.walk(sources)) {
            List<Path> all = files.filter(f -> f.toString().endsWith(".java")).collect(Collectors.toList());
            for (Path p : all) {
                String text = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                // A media session of our own would get the media keys instead of the app that plays.
                for (String word : new String[] {"onKeyDown", "onKeyUp", "onKeyLongPress", "setOnKeyListener", "new MediaSession(",
                        "MEDIA_BUTTON", "registerMediaButton", "setMediaController", "KEYCODE_VOICE", "KEYCODE_CALL"}) {
                    assertFalse(p.getFileName() + " has " + word, text.contains(word));
                }
                if (!text.contains("dispatchKeyEvent(")) continue;
                assertTrue(p.toString(), p.endsWith("HomeActivity.java"));
                String body = text.substring(text.indexOf("boolean dispatchKeyEvent("));
                body = body.substring(0, body.indexOf("\n    }"));
                assertTrue("every key goes on", body.contains("return super.dispatchKeyEvent(event);"));
                assertFalse("no other way out", body.replace("return super.dispatchKeyEvent(event);", "").contains("return"));
            }
        }
    }
}
