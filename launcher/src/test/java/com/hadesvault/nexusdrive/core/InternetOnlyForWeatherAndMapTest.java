/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Reads the sources and proves that only the weather and the map use the internet, and only through Https. */
public class InternetOnlyForWeatherAndMapTest {
    private static Path project(String path) {
        return find("launcher", path);
    }

    /** The tests run in the folder of the launcher or in the one above. */
    private static Path find(String module, String path) {
        for (String start : new String[]{"..", "."}) {
            Path p = Paths.get(start, module, "src/main", path);
            if (Files.exists(p)) return p;
        }
        throw new AssertionError("not found: " + path);
    }

    /** File name to text without comments. */
    private static Map<String, String> sources() throws IOException {
        Map<String, String> out = read(project("java/com/hadesvault/nexusdrive"));
        assertTrue(out.size() > 90);
        return out;
    }

    private static Map<String, String> read(Path folder) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(folder)) {
            files = walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
        Map<String, String> out = new TreeMap<>();
        for (Path p : files) {
            out.put(folder.relativize(p).toString().replace('\\', '/'),
                    new String(Files.readAllBytes(p), StandardCharsets.UTF_8)
                            .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)(^|\\s)//.*$", ""));
        }
        return out;
    }

    private static List<String> filesWith(String regex) throws IOException {
        List<String> out = new ArrayList<>();
        Pattern p = Pattern.compile(regex);
        for (Map.Entry<String, String> e : sources().entrySet()) {
            if (p.matcher(e.getValue()).find()) out.add(e.getKey());
        }
        return out;
    }

    @Test
    public void onlyHttpsOpensConnections() throws IOException {
        List<String> https = Collections.singletonList("core/Https.java");
        assertEquals(https, filesWith("openConnection|openStream"));
        assertEquals(https, filesWith("\\b(URL|URLConnection|HttpURLConnection|HttpsURLConnection)\\b"));
    }

    @Test
    public void theOnlyOtherSocketIsTheOneToTheAdapter() throws IOException {
        List<String> adapter = Collections.singletonList("obd/AdapterSocket.java");
        assertEquals(adapter, filesWith("\\bSocket\\b|SocketFactory|InetSocketAddress"));
        // Its network is a local one: OnlyGateWritesTest proves how it is chosen.
        assertEquals(adapter, filesWith("createSocket"));
    }

    @Test
    public void nothingElseCanReachTheInternet() throws IOException {
        assertEquals(Collections.emptyList(), filesWith("\\b(WebView|WebSettings|DownloadManager|DatagramSocket|"
                + "DatagramPacket|DatagramChannel|SocketChannel|MulticastSocket|ServerSocket|SSLSocket|HttpClient|"
                + "MediaPlayer|VideoView|bindProcessToNetwork|setProcessDefaultNetwork|requestNetwork)\\b"));
        // The signals of the car are read by PlayerProps of radar-core, which has a test of its own.
        assertEquals(Collections.emptyList(), filesWith("java\\.lang\\.reflect"));
        // It loads the modules named in core_extras, which is empty here: see ExtrasTest.
        assertEquals(Collections.singletonList("core/Extras.java"), filesWith("\\bClass\\.forName\\b"));
        assertEquals(Collections.emptyList(),
                filesWith("java\\.nio\\.channels|java\\.net\\.\\*|javax\\.net\\.ssl\\.SSL|"
                + "getAllByName|getByName\\("));
    }

    /** It is a part of the same app, and it only talks to NexusRadar on the player. */
    @Test
    public void theRadarClientHasNoNetworkAtAll() throws IOException {
        Map<String, String> files = read(find("../nexus-radar/radar-client", "java"));
        assertTrue(files.size() >= 3);
        Pattern p = Pattern.compile("java\\.net|javax\\.net|android\\.net\\.(?!Uri\\b)|java\\.nio\\.channels|"
                + "android\\.webkit|openConnection|openStream|\\w*Socket|DownloadManager|MediaPlayer|Class\\.forName|"
                + "java\\.lang\\.reflect");
        for (Map.Entry<String, String> e : files.entrySet()) {
            assertFalse(e.getKey(), p.matcher(e.getValue()).find());
        }
    }

    @Test
    public void onlyWeatherAndMapCallHttps() throws IOException {
        assertEquals(Arrays.asList("core/Core.java", "info/WeatherService.java", "map/MapChooser.java",
                "map/MapFinder.java", "map/MapTransfer.java", "map/OnlineMap.java"), filesWith("\\bHttps\\s*\\."));
        // Core only hands over the choice of the network.
        String core = sources().get("core/Core.java");
        assertEquals(1, core.split("\\bHttps\\s*\\.", -1).length - 1);
        assertTrue(core.contains("Https.use(internet);"));
    }

    /** Without the notification access of the music card the first page must not speak of it. */
    @Test
    public void theFirstPageAsksForNoNotificationAccess() throws IOException {
        String strings = new String(Files.readAllBytes(project("res/values/strings_home.xml")), StandardCharsets.UTF_8);
        for (String line : strings.split("\n")) {
            if (!line.contains("name=\"home_first_run")) continue;
            assertFalse(line, line.toLowerCase(java.util.Locale.ROOT).contains("notification"));
        }
        assertFalse(sources().get("home/FirstRunActivity.java").contains("NOTIFICATION"));
    }
}
