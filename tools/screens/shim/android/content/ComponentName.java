/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.content;

public final class ComponentName implements Comparable<ComponentName> {
    private final String pack;
    private final String name;

    public ComponentName(String pack, String name) {
        this.pack = pack;
        this.name = name;
    }

    public ComponentName(Context c, Class<?> type) {
        this(c.getPackageName(), type.getName());
    }

    public String getPackageName() {
        return pack;
    }

    public String getClassName() {
        return name;
    }

    public String flattenToString() {
        return pack + "/" + name;
    }

    public String flattenToShortString() {
        return flattenToString();
    }

    public static ComponentName unflattenFromString(String s) {
        int i = s.indexOf('/');
        return i < 0 ? null : new ComponentName(s.substring(0, i), s.substring(i + 1));
    }

    @Override
    public int compareTo(ComponentName o) {
        return flattenToString().compareTo(o.flattenToString());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ComponentName && compareTo((ComponentName) o) == 0;
    }

    @Override
    public int hashCode() {
        return flattenToString().hashCode();
    }

    @Override
    public String toString() {
        return flattenToString();
    }
}
