/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One line of the table of countries: roughly where it is, and how its map is called on the map server. */
final class Country {
    private static final String ALL = "*";

    final String name;
    /** Folder on the server, for example "asia/". */
    final String folder;
    final boolean drivesLeft;
    /** Names of its map, the best first. "*": everything in the folder belongs to it. */
    private final String[] names;
    /** South, north, west, east of each part. */
    private final double[][] boxes;
    /** Latitude and longitude of towns, many of them near borders. */
    private final double[][] places;

    private Country(String name, String folder, String[] names, boolean left, double[][] boxes, double[][] places) {
        this.name = name;
        this.folder = folder;
        this.names = names;
        this.drivesLeft = left;
        this.boxes = boxes;
        this.places = places;
    }

    static Country parse(String line) {
        String[] f = line.split("\\|");
        if (f.length != 6) throw new IllegalArgumentException("country");
        return new Country(f[0], f[1], f[2].split(","), f[3].equals("L"), numbers(f[4], ";", ",", 4),
                numbers(f[5], ",", " ", 2));
    }

    private static double[][] numbers(String text, String between, String inside, int each) {
        String[] parts = text.split(between);
        double[][] out = new double[parts.length][each];
        for (int i = 0; i < parts.length; i++) {
            String[] n = parts[i].trim().split(inside);
            if (n.length != each) throw new IllegalArgumentException("numbers");
            for (int k = 0; k < each; k++) out[i][k] = Double.parseDouble(n[k]);
        }
        return out;
    }

    /** The folder holds only parts of this country. */
    boolean onlyParts() {
        return names[0].equals(ALL);
    }

    /** Whether a map of this country, as owns() tells it, is only a part of it. */
    boolean isPart(String path) {
        return onlyParts() || path.indexOf('/', folder.length()) > 0;
    }

    boolean mayHold(double lat, double lon) {
        for (double[] b : boxes) {
            if (lat >= b[0] && lat <= b[1] && lon >= b[2] && lon <= b[3]) return true;
        }
        return false;
    }

    /** For the test of the table. */
    boolean townsInside() {
        for (double[] p : places) if (!mayHold(p[0], p[1])) return false;
        return true;
    }

    /** Kilometres to the nearest of its towns; good enough for comparing. */
    double distance(double lat, double lon) {
        double best = Double.MAX_VALUE;
        double narrow = Math.cos(Math.toRadians(lat));
        for (double[] p : places) {
            double y = lat - p[0];
            double x = Math.abs(lon - p[1]);
            if (x > 180) x = 360 - x;
            x *= narrow;
            best = Math.min(best, x * x + y * y);
        }
        return Math.sqrt(best) * 111.2;
    }

    /**
     * The entries of its folder page that are its map, best first: a file before a folder with parts of the country.
     *
     * @param entries names as MapCatalog.parse() gives them
     */
    List<String> pick(List<String> entries) {
        List<String> out = new ArrayList<>();
        if (onlyParts()) {
            for (String e : entries) if (!MapCatalog.isFolder(e)) out.add(e);
            return out;
        }
        for (int exact = 1; exact >= 0; exact--) {
            for (String wanted : names) {
                for (String e : entries) {
                    if (!MapCatalog.isFolder(e) && fits(stem(e), wanted, exact == 1) && !out.contains(e)) out.add(e);
                }
                for (String e : entries) {
                    if (MapCatalog.isFolder(e) && fits(stem(e), wanted, exact == 1) && !out.contains(e)) out.add(e);
                }
                if (!out.isEmpty()) return out;
            }
        }
        return out;
    }

    /** Whether a map of the server belongs to this country, for example "europe/germany/berlin.map" to Germany. */
    boolean owns(String path) {
        if (!path.startsWith(folder)) return false;
        String rest = path.substring(folder.length());
        int cut = rest.indexOf('/');
        String first = cut < 0 ? rest : rest.substring(0, cut + 1);
        if (onlyParts()) return true;
        for (String wanted : names) if (fits(stem(first), wanted, false)) return true;
        return false;
    }

    /** Not exact: the name is one of the words, as "singapore" in "malaysia-singapore-brunei". */
    private static boolean fits(String stem, String wanted, boolean exact) {
        return exact ? stem.equals(wanted) : ("-" + stem + "-").contains("-" + wanted + "-");
    }

    private static String stem(String entry) {
        String s = entry.toLowerCase(Locale.ROOT).replace('_', '-');
        return s.endsWith("/") ? s.substring(0, s.length() - 1)
                : s.endsWith(".map") ? s.substring(0, s.length() - 4) : s;
    }
}
