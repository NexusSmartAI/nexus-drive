/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package screens;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/** From the numbers of R to the files of the sources. */
public final class Res {
    private static final Map<Integer, String> NAMES = new HashMap<>();
    private static final Map<String, Element> VALUES = new HashMap<>();
    private static final Map<String, File> FILES = new HashMap<>();
    private static final Map<Integer, String> EXTRA = new HashMap<>();

    private Res() {
    }

    /** @param classes names of R, @param folders the res folders; a later one does not replace an earlier one */
    static void read(String[] classes, String[] folders) throws Exception {
        for (String c : classes) {
            for (String kind : new String[]{"string", "drawable", "color", "array", "plurals", "bool", "integer", "raw", "mipmap", "dimen"}) {
                try {
                    for (Field f : Class.forName(c + "$" + kind).getFields()) NAMES.put(f.getInt(null), kind + "/" + f.getName());
                } catch (ClassNotFoundException e) {
                    // This app has none of this kind.
                }
            }
        }
        for (String folder : folders) {
            for (File d : new File(folder).listFiles(File::isDirectory)) {
                String kind = d.getName().split("-")[0];
                if (kind.equals("values")) {
                    if (d.getName().equals("values")) for (File f : d.listFiles()) values(f);
                } else {
                    for (File f : d.listFiles()) FILES.putIfAbsent(kind + "/" + f.getName().split("\\.")[0], f);
                }
            }
        }
    }

    private static void values(File f) throws Exception {
        NodeList all = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f).getDocumentElement().getChildNodes();
        for (int i = 0; i < all.getLength(); i++) {
            if (!(all.item(i) instanceof Element)) continue;
            Element e = (Element) all.item(i);
            String kind = e.getTagName().endsWith("array") ? "array" : e.getTagName();
            VALUES.putIfAbsent(kind + "/" + e.getAttribute("name").replace('.', '_'), e);
        }
    }

    private static Element element(int id) {
        Element e = VALUES.get(name(id));
        if (e == null) throw new android.content.res.Resources.NotFoundException(name(id) + " 0x" + Integer.toHexString(id));
        return e;
    }

    public static String name(int id) {
        return NAMES.getOrDefault(id, "unknown");
    }

    public static File file(int id) {
        return FILES.get(name(id));
    }

    public static String value(int id) {
        String own = EXTRA.get(id);
        return own != null ? own : text(element(id));
    }

    /** A text that only another edition of the app has. @return its number, to use like one of R.string */
    public static int extra(String text) {
        int id = 0x7E000000 + EXTRA.size();
        EXTRA.put(id, text);
        return id;
    }

    private static String text(Element e) {
        String s = e.getTextContent().trim().replaceAll("\\s+", " ");
        if (s.startsWith("@string/")) return text(VALUES.get(s.substring(1)));
        if (s.length() > 1 && s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\\\u([0-9a-fA-F]{4})").matcher(s);
        s = m.replaceAll(r -> java.util.regex.Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(r.group(1), 16))));
        return s.replace("\\n", "\n").replace("\\'", "'").replace("\\\"", "\"").replace("\\@", "@").replace("\\?", "?");
    }

    public static int color(int id) {
        String s = element(id).getTextContent().trim();
        return s.startsWith("@color/") ? android.graphics.Color.parseColor(VALUES.get(s.substring(1)).getTextContent().trim())
                : android.graphics.Color.parseColor(s);
    }

    public static String[] array(int id) {
        NodeList items = element(id).getElementsByTagName("item");
        String[] out = new String[items.getLength()];
        for (int i = 0; i < out.length; i++) out[i] = text((Element) items.item(i));
        return out;
    }

    public static String plural(int id, int n) {
        NodeList items = element(id).getElementsByTagName("item");
        String other = "";
        for (int i = 0; i < items.getLength(); i++) {
            Element e = (Element) items.item(i);
            if (n == 1 && e.getAttribute("quantity").equals("one")) return text(e);
            if (e.getAttribute("quantity").equals("other")) other = text(e);
        }
        return other;
    }
}
