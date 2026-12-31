/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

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

/**
 * Reads the sources: every setting that people had before the first page with tiles is still a row of some section, and every
 * section is registered. That each of them is in a group behind "More" is in SettingsGroupsTest.
 */
public class EverySettingTest {
    private static final String[] KEYS = {"HomeKeys.DRIVER_SIDE", "HomeKeys.HIDDEN", "HomeKeys.shown",
            "CoreKeys.SPEED_UNIT", "CoreKeys.TEMPERATURE_UNIT", "CoreKeys.THEME", "MapKeys.AUTO", "MapKeys.ONLINE",
            "MapKeys.ORIENTATION", "MapKeys.REGION", "MapKeys.SOURCE", "MapKeys.NAVIGATION_APP", "InfoKeys.WEATHER_ON",
            "InfoKeys.CAMERA_APP", "InfoKeys.CAMERA_AUTO", "InfoKeys.CAMERA_ID", "InfoKeys.CAMERA_MODE",
            "InfoKeys.CAMERA_PLACE_HINT", "InfoKeys.PHONE_APP", "ObdKeys.KIND", "ObdKeys.BLUETOOTH", "ObdKeys.WIFI", "ObdKeys.SHOWN"};

    private static List<Path> files(String end) throws IOException {
        for (String start : new String[]{"src/main/java", "launcher/src/main/java"}) {
            Path p = Paths.get(start, "com", "hadesvault", "nexusdrive");
            if (!Files.isDirectory(p)) continue;
            try (Stream<Path> walk = Files.walk(p)) {
                return walk.filter(f -> f.toString().endsWith(end + ".java")).collect(Collectors.toList());
            }
        }
        throw new AssertionError("sources not found");
    }

    private static String all(List<Path> files) throws IOException {
        StringBuilder out = new StringBuilder();
        for (Path f : files) out.append(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
        return out.toString();
    }

    @Test
    public void noSettingIsLost() throws IOException {
        List<Path> sections = files("Section");
        sections.addAll(files("MapChooser"));
        String text = all(sections);
        for (String key : KEYS) assertTrue(key, text.contains(key));
    }

    @Test
    public void everySectionIsRegistered() throws IOException {
        String modules = all(files("Module"));
        for (Path f : files("Section")) {
            String name = f.getFileName().toString().replace(".java", "");
            // The parent of the sections in this package, and the interface.
            if (name.equals("HomeSection") || name.equals("SettingsSection")) continue;
            assertTrue(name, modules.contains("settings(new " + name + "("));
        }
    }
}
