/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

/** The home screen has one way to a camera, and it asks the rule of Radar just before it opens one. */
public class CameraWaysTest {
    private static Map<String, String> sources() throws IOException {
        Map<String, String> out = new TreeMap<>();
        try (Stream<Path> all = Files.walk(new File("src/main/java").toPath())) {
            for (Path p : all.filter(x -> x.toString().endsWith(".java")).collect(Collectors.toList())) {
                out.put(p.getFileName().toString(), new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
            }
        }
        assertTrue(out.size() > 50);
        return out;
    }

    @Test
    public void onlyThePreviewOpensACameraAndAsksFirst() throws IOException {
        Map<String, String> all = sources();
        String text = all.get("CameraPreview.java");
        all.values().removeIf(t -> !t.contains(".openCamera("));
        assertEquals("[CameraPreview.java]", all.keySet().toString());
        int asks = text.indexOf("CameraGuard.forbidden(app)");
        assertTrue(asks > 0 && asks < text.indexOf(".openCamera("));
        assertEquals("one place only", text.indexOf(".openCamera("), text.lastIndexOf(".openCamera("));
    }

    @Test
    public void onlyTheSettingsWithTheWarningAllowCameras() throws IOException {
        Map<String, String> all = sources();
        all.values().removeIf(t -> !t.contains("CameraConsent.give("));
        assertEquals("[CameraSection.java]", all.keySet().toString());
    }
}
