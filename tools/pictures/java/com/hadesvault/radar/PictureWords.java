/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar;

import com.hadesvault.radar.core.detect.Kind;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

/** The words of Radar, read from its resources. A word that is not there any more is a fault. */
public final class PictureWords {
    private final Map<String, String> words = new HashMap<>();

    /** @param values the folder res/values */
    public PictureWords(File values) throws Exception {
        for (File f : values.listFiles((d, n) -> n.startsWith("strings_"))) {
            NodeList all = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f).getElementsByTagName("string");
            for (int i = 0; i < all.getLength(); i++) {
                Element e = (Element) all.item(i);
                words.put(e.getAttribute("name"), e.getTextContent().replace("\\'", "'").replace("\\\"", "\""));
            }
        }
    }

    public String get(String name, String... values) {
        String s = words.get(name);
        if (s == null) throw new IllegalArgumentException("No text " + name);
        for (int i = 0; i < values.length; i++) s = s.replace("%" + (i + 1) + "$s", values[i]);
        return s;
    }

    public String kind(Kind k) {
        return get("kind_" + file(k));
    }

    /** The name of its drawable and of its text. */
    public static String file(Kind k) {
        return k == Kind.VEHICLE_OR_CYCLE ? "vehicle" : k.name().toLowerCase(Locale.ROOT);
    }
}
