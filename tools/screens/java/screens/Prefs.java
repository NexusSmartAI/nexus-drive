/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package screens;

import android.content.SharedPreferences;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/** Settings that live as long as the tool. */
public final class Prefs {
    private static final Map<String, Map<String, Object>> FILES = new HashMap<>();

    private Prefs() {
    }

    static void clear() {
        FILES.clear();
    }

    public static SharedPreferences of(String file) {
        Map<String, Object> m = FILES.computeIfAbsent(file, f -> new HashMap<>());
        SharedPreferences.Editor[] editor = {null};
        editor[0] = proxy(SharedPreferences.Editor.class, (name, a) -> {
            if (name.startsWith("put")) m.put((String) a[0], a[1]);
            else if (name.equals("remove")) m.remove(a[0]);
            else if (name.equals("clear")) m.clear();
            else return name.equals("commit") ? true : null;
            return editor[0];
        });
        return proxy(SharedPreferences.class, (name, a) -> {
            if (name.equals("edit")) return editor[0];
            if (name.equals("contains")) return m.containsKey(a[0]);
            if (name.equals("getAll")) return new HashMap<>(m);
            if (!name.startsWith("get")) return null;
            Object v = m.get(a[0]);
            return v == null ? a[1] : v;
        });
    }

    interface Answer {
        Object to(String method, Object[] args);
    }

    static <T> T proxy(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> answer.to(m.getName(), a)));
    }
}
