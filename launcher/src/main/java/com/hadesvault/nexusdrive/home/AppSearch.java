/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToIntBiFunction;

/** Sorting and searching of apps. */
final class AppSearch {
    private AppSearch() {
    }

    /** Lower case without accents, so that "cafe" finds "Café". */
    static String plain(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{Mn}+", "").toLowerCase(Locale.ROOT).trim();
    }

    static List<AppEntry> sorted(Collection<AppEntry> apps, Locale locale) {
        Collator collator = Collator.getInstance(locale);
        collator.setStrength(Collator.SECONDARY);
        List<AppEntry> out = new ArrayList<>(apps);
        out.sort(Comparator.comparing((AppEntry a) -> a.label, collator::compare)
                .thenComparing(a -> a.component));
        return out;
    }

    /** Apps that match and are not hidden. Names that start with the text come first, then words, then the rest. */
    static List<AppEntry> find(List<AppEntry> sorted, String query, Collection<String> hidden) {
        String q = plain(query);
        List<List<AppEntry>> ranks = Arrays.asList(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (AppEntry a : sorted) {
            if (hidden.contains(a.component)) continue;
            int rank = rank(a.searchText, q);
            if (rank >= 0) ranks.get(rank).add(a);
        }
        List<AppEntry> out = new ArrayList<>();
        for (List<AppEntry> r : ranks) out.addAll(r);
        return out;
    }

    private static int rank(String text, String query) {
        if (query.isEmpty() || text.startsWith(query)) return 0;
        int at = text.indexOf(query);
        if (at < 0) return -1;
        for (; at >= 0; at = text.indexOf(query, at + 1)) {
            if (!Character.isLetterOrDigit(text.charAt(at - 1))) return 1;
        }
        return 2;
    }

    /** Apps with a score above 0 first, best first; the others keep their order. */
    static List<AppEntry> suggested(List<AppEntry> sorted, ToIntBiFunction<String, String> score) {
        if (score == null) return sorted;
        Map<AppEntry, Integer> points = new HashMap<>();
        for (AppEntry a : sorted) points.put(a, Math.max(0, score.applyAsInt(a.label, a.packageName)));
        List<AppEntry> out = new ArrayList<>(sorted);
        out.sort(Comparator.comparingInt(a -> -points.get(a)));
        return out;
    }
}
