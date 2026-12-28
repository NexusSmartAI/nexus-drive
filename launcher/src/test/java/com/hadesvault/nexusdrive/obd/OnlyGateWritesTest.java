/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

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
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Reads the sources and proves that nothing but the gate can write to the adapter. */
public class OnlyGateWritesTest {
    private static Path sources() {
        for (String start : new String[]{"src/main/java", "launcher/src/main/java"}) {
            Path p = Paths.get(start, "com", "hadesvault", "nexusdrive");
            if (Files.isDirectory(p)) return p;
        }
        throw new AssertionError("sources not found from " + Paths.get("").toAbsolutePath());
    }

    /** File name to text without comments. */
    private static Map<String, String> read(Path folder) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(folder)) {
            files = walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
        Map<String, String> out = new TreeMap<>();
        for (Path p : files) {
            String text = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
            // Unicode escapes could hide a word from this test.
            assertFalse("unicode escape in code: " + p, folder.endsWith("obd") && text.contains("\\u"));
            out.put(folder.relativize(p).toString().replace('\\', '/'),
                    text.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)(^|\\s)//.*$", ""));
        }
        return out;
    }

    private static List<String> filesWith(Map<String, String> files, String regex) {
        List<String> out = new ArrayList<>();
        Pattern p = Pattern.compile(regex);
        for (Map.Entry<String, String> e : files.entrySet()) {
            if (p.matcher(e.getValue()).find()) out.add(e.getKey());
        }
        return out;
    }

    private static int count(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int n = 0;
        while (m.find()) n++;
        return n;
    }

    @Test
    public void onlyTheGateKnowsTheStream() throws IOException {
        Map<String, String> obd = read(sources().resolve("obd"));
        assertTrue(obd.size() > 20);
        List<String> gate = Collections.singletonList("ObdGate.java");
        assertEquals(gate, filesWith(obd, "\\bOutputStream\\b"));
        assertEquals(gate, filesWith(obd, "\\.\\s*write\\w*\\s*\\("));
        assertEquals(gate, filesWith(obd, "\\.\\s*flush\\s*\\("));
        assertEquals(1, count(obd.get("ObdGate.java"), "\\.\\s*write\\s*\\("));
        // The stream stays inside: private, and no method gives it away.
        assertTrue(obd.get("ObdGate.java").contains("private final OutputStream out;"));
        assertEquals(0, count(obd.get("ObdGate.java"), "return\\s+out\\b"));
    }

    @Test
    public void theStreamGoesStraightIntoTheGate() throws IOException {
        Map<String, String> obd = read(sources().resolve("obd"));
        List<String> socket = Collections.singletonList("AdapterSocket.java");
        assertEquals(socket, filesWith(obd, "getOutputStream"));
        assertEquals(socket, filesWith(obd, "new\\s+ObdGate\\b"));
        List<String> lines = new ArrayList<>();
        for (String line : obd.get("AdapterSocket.java").split("\n")) {
            if (line.contains("getOutputStream")) lines.add(line.trim());
        }
        assertEquals(Collections.singletonList("return new ObdGate(bluetooth != null ? bluetooth.getOutputStream()"
                + " : tcp.getOutputStream());"), lines);
    }

    @Test
    public void noOtherWayOut() throws IOException {
        Map<String, String> obd = read(sources().resolve("obd"));
        assertEquals(Collections.emptyList(), filesWith(obd, "\\b(Writer|\\w+Writer|PrintStream|(?!get)\\w+OutputStream|"
                + "\\w*Channel|DatagramSocket|DatagramPacket|URL|URLConnection|FileDescriptor|ParcelFileDescriptor|"
                + "Runtime|ProcessBuilder|BluetoothGatt\\w*|UsbManager|Usb\\w+|sendUrgentData|ServerSocket|"
                + "BluetoothServerSocket)\\b"));
        // Reflection could go around the gate.
        assertEquals(Collections.emptyList(), filesWith(obd, "java\\.lang\\.(reflect|invoke)|Class\\.forName|"
                + "getDeclared|getMethod|setAccessible|\\bnative\\b"));
        assertEquals(Collections.singletonList("AdapterSocket.java"), filesWith(obd, "\\b(Bluetooth)?Socket\\b"));
    }

    /** A socket that is not made by a chosen network would use mobile data or a VPN. */
    @Test
    public void wifiNeverUsesTheDefaultNetwork() throws IOException {
        String code = read(sources().resolve("obd")).get("AdapterSocket.java");
        assertEquals(0, count(code, "new\\s+Socket\\b|SocketFactory\\s*\\.\\s*getDefault|bindProcessToNetwork"));
        assertEquals(1, count(code, "createSocket\\s*\\("));
        assertEquals(1, count(code, "network\\.getSocketFactory\\(\\)"));
        assertTrue(AdapterAddress.localNetwork(true, false, false, false));
        assertTrue(AdapterAddress.localNetwork(false, true, false, false));
        assertFalse("no known way", AdapterAddress.localNetwork(false, false, false, false));
        assertFalse("mobile data", AdapterAddress.localNetwork(false, false, true, false));
        assertFalse("VPN over Wi-Fi", AdapterAddress.localNetwork(true, false, false, true));
        assertFalse("Wi-Fi with mobile data", AdapterAddress.localNetwork(true, false, true, false));
    }

    @Test
    public void noOtherPackageOpensALine() throws IOException {
        Map<String, String> all = read(sources());
        assertEquals(Collections.singletonList("obd/AdapterSocket.java"),
                filesWith(all, "\\bBluetoothSocket\\b|java\\.net\\.Socket\\b|createRfcommSocket"));
        assertEquals(Collections.emptyList(), all.keySet().stream()
                .filter(f -> !f.startsWith("obd/") && all.get(f).contains("ObdGate")).collect(Collectors.toList()));
    }
}
