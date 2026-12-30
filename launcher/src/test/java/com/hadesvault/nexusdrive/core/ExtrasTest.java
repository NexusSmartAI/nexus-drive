/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

public class ExtrasTest {
    private final List<String> reports = new ArrayList<>();
    private final Registry registry = new Registry((tag, t) -> reports.add(tag));

    /** Loaded by name. */
    public static final class Probe implements FeatureModule {
        @Override
        public void register(Registry registry) {
            registry.cache(level -> { });
            registry.home(new HomeListener() {
                @Override
                public void shown(android.app.Activity home) {
                    throw new IllegalStateException();
                }

                @Override
                public void hidden(android.app.Activity home) {
                }
            });
            registry.facts("probe", new FactSource() {
                @Override
                public Map<String, Object> now() {
                    return Collections.singletonMap("a", 1);
                }

                @Override
                public Cancel ask(Consumer<Map<String, Object>> done) {
                    return Cancel.NONE;
                }
            });
        }
    }

    @Test
    public void thisAppNamesNone() throws Exception {
        File file = new File("src/main/res/values/core_extras.xml");
        if (!file.exists()) file = new File("launcher", file.getPath());
        org.w3c.dom.Document d = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        assertEquals(1, d.getElementsByTagName("string-array").getLength());
        assertEquals(0, d.getElementsByTagName("item").getLength());
        Extras.add(registry);
        assertTrue(registry.homeListeners().isEmpty());
        assertTrue(reports.isEmpty());
    }

    /** Nothing else may load a class by its name or look into one. The signals of the car are read by one class of radar-core. */
    @Test
    public void onlyExtrasLoadsClassesByName() throws Exception {
        Path sources = Paths.get("src/main/java");
        if (!Files.exists(sources)) sources = Paths.get("launcher/src/main/java");
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(sources)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).collect(Collectors.toList())) {
                String text = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                if (text.contains("Class.forName") || text.contains("java.lang.reflect")) found.add(p.getFileName().toString());
            }
        }
        assertEquals(Collections.singletonList("Extras.java"), found);
    }

    @Test
    public void aNamedModuleIsLoadedAndABrokenOneIsReported() {
        Extras.add(registry, "no.such.Module", "java.lang.String", Probe.class.getName());
        assertEquals("[module_extra, module_extra]", reports.toString());
        assertEquals(1, registry.homeListeners().size());
        assertEquals(1, registry.facts("probe").now().get("a"));
        assertNull(registry.facts("other"));
        registry.homeShown(null);
        registry.homeHidden(null);
        assertEquals("home_listener", reports.get(2));
        assertEquals(3, reports.size());
    }
}
