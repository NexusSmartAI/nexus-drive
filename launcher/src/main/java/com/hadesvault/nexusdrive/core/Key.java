/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * A typed setting. Values are stored as text; a missing, damaged or out-of-range value reads as the default.
 * Names start with the package that owns the key, for example "map.north_up".
 */
public abstract class Key<T> {
    static final int MAX_STORED = 8192;

    public final String name;
    public final T fallback;

    private Key(String name, T fallback) {
        if (!name.matches("[a-z]+\\.[a-z0-9_]+")) throw new IllegalArgumentException("key name");
        this.name = name;
        this.fallback = Objects.requireNonNull(fallback);
    }

    /** @return the value, or null when the text is not valid for this key */
    abstract T parse(String text);

    abstract String format(T value);

    final T decode(String text) {
        if (text == null || text.length() > MAX_STORED) return fallback;
        T value = parse(text);
        return value == null ? fallback : value;
    }

    /** Without control characters. Runs each time a text is read, and nearly every text is clean already. */
    static String clean(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < ' ' || c == 0x7F) return text.replaceAll("\\p{Cntrl}", "");
        }
        return text;
    }

    public static Key<Boolean> bool(String name, boolean fallback) {
        return new Key<>(name, fallback) {
            @Override
            Boolean parse(String text) {
                if (text.equals("1")) return true;
                return text.equals("0") ? false : null;
            }

            @Override
            String format(Boolean value) {
                return value ? "1" : "0";
            }
        };
    }

    /** A whole number. Values outside min..max are not accepted. */
    public static Key<Long> number(String name, long fallback, long min, long max) {
        return new Key<>(name, fallback) {
            @Override
            Long parse(String text) {
                try {
                    long v = Long.parseLong(text);
                    return v < min || v > max ? null : v;
                } catch (NumberFormatException e) {
                    return null;
                }
            }

            @Override
            String format(Long value) {
                return Long.toString(Math.max(min, Math.min(max, value)));
            }
        };
    }

    /** One line of text. Control characters are removed and the length is cut. */
    public static Key<String> text(String name, String fallback, int maxLength) {
        return new Key<>(name, fallback) {
            @Override
            String parse(String text) {
                return format(text);
            }

            @Override
            String format(String value) {
                String clean = clean(value);
                return clean.length() > maxLength ? clean.substring(0, maxLength) : clean;
            }
        };
    }

    public static <E extends Enum<E>> Key<E> choice(String name, E fallback) {
        Class<E> type = fallback.getDeclaringClass();
        return new Key<>(name, fallback) {
            @Override
            E parse(String text) {
                for (E e : type.getEnumConstants()) {
                    if (e.name().toLowerCase(Locale.ROOT).equals(text)) return e;
                }
                return null;
            }

            @Override
            String format(E value) {
                return value.name().toLowerCase(Locale.ROOT);
            }
        };
    }

    /** An ordered list of short texts (IDs, component names). Empty items and extra items are dropped. */
    public static Key<List<String>> list(String name, List<String> fallback, int maxItems) {
        return new Key<>(name, Collections.unmodifiableList(new ArrayList<>(fallback))) {
            @Override
            List<String> parse(String text) {
                List<String> out = new ArrayList<>();
                for (String item : text.split("\n")) {
                    if (!item.isEmpty() && out.size() < maxItems) out.add(item);
                }
                return Collections.unmodifiableList(out);
            }

            @Override
            String format(List<String> value) {
                StringBuilder b = new StringBuilder();
                int n = 0;
                for (String item : value) {
                    String clean = clean(item);
                    if (clean.isEmpty() || n == maxItems) continue;
                    if (b.length() + clean.length() + 1 > MAX_STORED) break;
                    if (n++ > 0) b.append('\n');
                    b.append(clean);
                }
                return b.toString();
            }
        };
    }
}
