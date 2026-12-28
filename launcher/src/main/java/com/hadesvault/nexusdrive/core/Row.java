/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.List;
import java.util.function.ToIntBiFunction;

/** One line of a settings page. It only describes; home draws it and saves the value. */
public final class Row {
    public enum Kind { INFO, SWITCH, CHOICE, TEXT, ACTION, APP }

    public final Kind kind;
    public final CharSequence title;
    /** Explanation or current value; may be empty. For CHOICE, TEXT and APP home adds the current value. */
    public final CharSequence summary;
    /** SWITCH: Key of Boolean. CHOICE: any key. TEXT: Key of String. APP: Key of String. Otherwise null. */
    public final Key<?> key;
    /** CHOICE: the possible values and their names, same length. */
    public final List<?> values;
    public final List<? extends CharSequence> labels;
    /** ACTION: what a tap does. */
    public final Runnable action;
    /** APP: gets label and package name, gives a score; apps above 0 are listed first as suggestions. */
    public final ToIntBiFunction<String, String> suggest;
    /** Called on the main thread after home has saved a new value; may be null. */
    public Runnable changed;
    public boolean enabled = true;

    private Row(Kind kind, CharSequence title, CharSequence summary, Key<?> key, List<?> values,
                List<? extends CharSequence> labels, Runnable action, ToIntBiFunction<String, String> suggest) {
        this.kind = kind;
        this.title = title;
        this.summary = summary;
        this.key = key;
        this.values = values;
        this.labels = labels;
        this.action = action;
        this.suggest = suggest;
    }

    public static Row info(CharSequence title, CharSequence summary) {
        return new Row(Kind.INFO, title, summary, null, null, null, null, null);
    }

    public static Row toggle(CharSequence title, CharSequence summary, Key<Boolean> key) {
        return new Row(Kind.SWITCH, title, summary, key, null, null, null, null);
    }

    public static <T> Row choice(CharSequence title, CharSequence summary, Key<T> key, List<T> values,
                                 List<? extends CharSequence> labels) {
        if (values.size() != labels.size()) throw new IllegalArgumentException("one label for each value");
        return new Row(Kind.CHOICE, title, summary, key, values, labels, null, null);
    }

    public static Row text(CharSequence title, CharSequence summary, Key<String> key) {
        return new Row(Kind.TEXT, title, summary, key, null, null, null, null);
    }

    public static Row action(CharSequence title, CharSequence summary, Runnable action) {
        return new Row(Kind.ACTION, title, summary, null, null, null, action, null);
    }

    /**
     * Lets the user choose an installed app. The key gets the flattened component name
     * (ComponentName.flattenToString()), or "" for none. Open it with Launch.app().
     */
    public static Row app(CharSequence title, CharSequence summary, Key<String> key,
                          ToIntBiFunction<String, String> suggest) {
        return new Row(Kind.APP, title, summary, key, null, null, null, suggest);
    }

    public Row onChanged(Runnable r) {
        changed = r;
        return this;
    }

    public Row enabled(boolean on) {
        enabled = on;
        return this;
    }

    /** Saves one of the values of a CHOICE row, by its index. */
    @SuppressWarnings("unchecked")
    public void choose(Settings settings, int index) {
        settings.set((Key<Object>) key, values.get(index));
        if (changed != null) changed.run();
    }

    /** Index of the current value of a CHOICE row, or -1. */
    public int chosen(Settings settings) {
        return values.indexOf(settings.get(key));
    }
}
