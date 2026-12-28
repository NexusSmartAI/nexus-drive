/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A small strict JSON reader for untrusted replies: limited depth and count of values.
 * Gives Map, List, String, Double, Boolean or null. Free of Android types, so it can be tested.
 */
final class Json {
    static final class BadJson extends Exception {
        BadJson(String message) {
            super(message);
        }
    }

    private static final int MAX_DEPTH = 8;
    private static final int MAX_VALUES = 5000;

    private final String text;
    private int at;
    private int values;

    private Json(String text) {
        this.text = text;
    }

    static Object parse(String text) throws BadJson {
        Json j = new Json(text);
        Object value = j.value(0);
        j.space();
        if (j.at != text.length()) throw new BadJson("text after the end");
        return value;
    }

    /** The value as a map; an empty map when it is something else. */
    @SuppressWarnings("unchecked")
    static Map<String, Object> map(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : new HashMap<>();
    }

    @SuppressWarnings("unchecked")
    static List<Object> list(Object value) {
        return value instanceof List ? (List<Object>) value : new ArrayList<>();
    }

    /** The value as a number, or NaN. */
    static double number(Object value) {
        return value instanceof Double ? (Double) value : Double.NaN;
    }

    private Object value(int depth) throws BadJson {
        if (depth > MAX_DEPTH) throw new BadJson("too deep");
        if (++values > MAX_VALUES) throw new BadJson("too many values");
        space();
        char c = peek();
        switch (c) {
            case '{':
                return object(depth);
            case '[':
                return array(depth);
            case '"':
                return string();
            case 't':
                return word("true", Boolean.TRUE);
            case 'f':
                return word("false", Boolean.FALSE);
            case 'n':
                return word("null", null);
            default:
                return number();
        }
    }

    private Map<String, Object> object(int depth) throws BadJson {
        Map<String, Object> out = new HashMap<>();
        at++;
        space();
        if (peek() == '}') {
            at++;
            return out;
        }
        while (true) {
            space();
            if (peek() != '"') throw new BadJson("name expected");
            String name = string();
            space();
            if (next() != ':') throw new BadJson("colon expected");
            out.put(name, value(depth + 1));
            space();
            char c = next();
            if (c == '}') return out;
            if (c != ',') throw new BadJson("comma expected");
        }
    }

    private List<Object> array(int depth) throws BadJson {
        List<Object> out = new ArrayList<>();
        at++;
        space();
        if (peek() == ']') {
            at++;
            return out;
        }
        while (true) {
            out.add(value(depth + 1));
            space();
            char c = next();
            if (c == ']') return out;
            if (c != ',') throw new BadJson("comma expected");
        }
    }

    private String string() throws BadJson {
        StringBuilder b = new StringBuilder();
        at++;
        while (true) {
            char c = next();
            if (c == '"') return b.toString();
            if (c < 0x20) throw new BadJson("control character");
            if (c != '\\') {
                b.append(c);
                continue;
            }
            c = next();
            switch (c) {
                case '"':
                case '\\':
                case '/':
                    b.append(c);
                    break;
                case 'b':
                    b.append('\b');
                    break;
                case 'f':
                    b.append('\f');
                    break;
                case 'n':
                    b.append('\n');
                    break;
                case 'r':
                    b.append('\r');
                    break;
                case 't':
                    b.append('\t');
                    break;
                case 'u':
                    int code = 0;
                    for (int i = 0; i < 4; i++) {
                        int digit = Character.digit(next(), 16);
                        if (digit < 0) throw new BadJson("bad escape");
                        code = code * 16 + digit;
                    }
                    b.append((char) code);
                    break;
                default:
                    throw new BadJson("bad escape");
            }
        }
    }

    private Double number() throws BadJson {
        int from = at;
        while (at < text.length() && "+-.eE0123456789".indexOf(text.charAt(at)) >= 0) at++;
        String s = text.substring(from, at);
        if (s.length() > 40 || !s.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")) {
            throw new BadJson("bad number");
        }
        return Double.valueOf(s);
    }

    private Object word(String word, Object value) throws BadJson {
        if (!text.startsWith(word, at)) throw new BadJson("bad word");
        at += word.length();
        return value;
    }

    private void space() {
        while (at < text.length() && " \t\r\n".indexOf(text.charAt(at)) >= 0) at++;
    }

    private char peek() throws BadJson {
        if (at >= text.length()) throw new BadJson("ends too early");
        return text.charAt(at);
    }

    private char next() throws BadJson {
        char c = peek();
        at++;
        return c;
    }
}
