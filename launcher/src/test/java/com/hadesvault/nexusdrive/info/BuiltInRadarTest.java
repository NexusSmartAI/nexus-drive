/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.radar.client.RadarContract;
import com.hadesvault.radar.core.car.Turn;
import com.hadesvault.radar.core.source.Place;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

/** What must be true so that the built-in Radar cannot harm the home screen, and speaks of the right app. */
public class BuiltInRadarTest {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final String RADAR = "com.hadesvault.radar.";

    private static File file(String path) {
        File f = new File("src/main/" + path);
        return f.exists() ? f : new File("launcher/src/main/" + path);
    }

    private static Element xml(File f) throws Exception {
        DocumentBuilderFactory x = DocumentBuilderFactory.newInstance();
        x.setNamespaceAware(true);
        return x.newDocumentBuilder().parse(f).getDocumentElement();
    }

    private static Map<String, Element> radarComponents() throws Exception {
        Map<String, Element> found = new HashMap<>();
        Element app = (Element) xml(file("AndroidManifest.xml")).getElementsByTagName("application").item(0);
        for (String kind : new String[]{"activity", "service", "receiver", "provider"}) {
            NodeList all = app.getElementsByTagName(kind);
            for (int i = 0; i < all.getLength(); i++) {
                Element e = (Element) all.item(i);
                String name = e.getAttributeNS(ANDROID, "name");
                if (name.startsWith(RADAR)) found.put(name.substring(RADAR.length()), e);
            }
        }
        return found;
    }

    @Test
    public void allOfRadarRunsInItsOwnProcessAndIsClosedToOtherApps() throws Exception {
        Map<String, Element> all = radarComponents();
        Set<String> wanted = new HashSet<>();
        for (String s : new String[]{"outside.RadarService", "outside.PanelService", "outside.StatusWidget",
                "outside.StartReceiver", "outside.SetUpReceiver", "ui.MainActivity"}) wanted.add(s);
        assertEquals(wanted, all.keySet());
        for (Map.Entry<String, Element> e : all.entrySet()) {
            assertEquals(e.getKey(), RadarProcess.NAME, e.getValue().getAttributeNS(ANDROID, "process"));
            assertEquals(e.getKey(), "false", e.getValue().getAttributeNS(ANDROID, "exported"));
        }
    }

    /**
     * Off in the package: most players have nothing for Radar to look at, and nothing should start there. RadarProcess switches
     * it on when "Start with the car" is on. Beside a 360 app of the maker Radar sets that itself, after its first run.
     */
    @Test
    public void nothingStartsWithThePlayerUntilRadarHasRunOnce() throws Exception {
        assertEquals("false", radarComponents().get("outside.StartReceiver").getAttributeNS(ANDROID, "enabled"));
    }

    @Test
    public void onlyTheProcessOfRadarIsTakenForIt() {
        assertTrue(RadarProcess.is("com.hadesvault.nexusdrive:radar"));
        assertTrue(RadarProcess.is("com.hadesvault.nexusdrive.trial:radar"));
        assertFalse(RadarProcess.is("com.hadesvault.nexusdrive"));
        assertFalse(RadarProcess.is("com.hadesvault.radar"));
        assertFalse(RadarProcess.is(""));
        assertFalse("unknown: the home screen must work", RadarProcess.is(null));
    }

    @Test
    public void theNameOfTheProcessEndsAtTheFirstZero() {
        byte[] text = "com.hadesvault.nexusdrive:radar\0\0\0rest".getBytes(StandardCharsets.UTF_8);
        assertEquals("com.hadesvault.nexusdrive:radar", RadarProcess.first(text, text.length));
        assertEquals("com", RadarProcess.first(text, 3));
        assertEquals("", RadarProcess.first(text, -1));
    }

    /** The card needs onSetUp() and startNow(). */
    @Test
    public void thePanelIsNewEnough() {
        assertTrue(RadarContract.VERSION >= 4);
    }

    @Test
    public void radarHearsWhetherTheCarDrivesBackwards() {
        for (com.hadesvault.nexusdrive.core.Reversing.State s : com.hadesvault.nexusdrive.core.Reversing.State.values()) {
            assertEquals(s.name(), RadarProcess.forRadar(s).name());
        }
    }

    /** For the large picture of the live page: rear while reversing, then the side of the signal, else its own choice. */
    @Test
    public void theLivePageFollowsTheCar() {
        com.hadesvault.nexusdrive.core.Reversing.State[] car = {com.hadesvault.nexusdrive.core.Reversing.State.NO};
        RadarProcess.Launcher host = new RadarProcess.Launcher(() -> car[0]);
        assertNull(host.wantedView(Turn.NONE));
        assertNull("nobody knows the side", host.wantedView(Turn.ON));
        assertEquals(Place.LEFT, host.wantedView(Turn.LEFT));
        assertEquals(Place.RIGHT, host.wantedView(Turn.RIGHT));
        car[0] = com.hadesvault.nexusdrive.core.Reversing.State.YES;
        assertEquals(Place.REAR, host.wantedView(Turn.NONE));
        assertEquals(Place.REAR, host.wantedView(Turn.LEFT));
        car[0] = com.hadesvault.nexusdrive.core.Reversing.State.UNKNOWN;
        assertEquals(Place.LEFT, host.wantedView(Turn.LEFT));
    }

    private static Map<String, String> texts(File f) throws Exception {
        assertTrue(f.getPath(), f.exists());
        Map<String, String> texts = new HashMap<>();
        NodeList all = xml(f).getElementsByTagName("string");
        for (int i = 0; i < all.getLength(); i++) {
            texts.put(((Element) all.item(i)).getAttribute("name"), all.item(i).getTextContent());
        }
        return texts;
    }

    /** A text whose name is gone in radar-host would silently bring back the words of the separate app. */
    @Test
    public void eachTextOfOursReplacesOneOfRadar() throws Exception {
        Map<String, String> ours = texts(file("res/values/strings_radar.xml"));
        Map<String, String> theirs = new HashMap<>();
        File values = new File(file("AndroidManifest.xml").getAbsoluteFile().getParentFile().getParentFile()
                .getParentFile().getParentFile().getParentFile(), "nexus-radar/radar-host/src/main/res/values");
        for (String name : new String[]{"strings_ui.xml", "strings_outside.xml", "strings_shared.xml"}) {
            theirs.putAll(texts(new File(values, name)));
        }
        for (String name : ours.keySet()) assertNotNull(name, theirs.get(name));

        // Rows and pages that a launcher leaves out may keep the words of the separate app.
        Set<String> notShown = new HashSet<>();
        for (String s : new String[]{"app_name", "other_radar"}) notShown.add(s);
        StringBuilder wrong = new StringBuilder();
        for (Map.Entry<String, String> e : theirs.entrySet()) {
            String text = ours.getOrDefault(e.getKey(), e.getValue());
            if (text.contains("NexusRadar") && !notShown.contains(e.getKey())) {
                wrong.append(e.getKey()).append(": ").append(text).append('\n');
            }
        }
        assertEquals("", wrong.toString());
    }
}
