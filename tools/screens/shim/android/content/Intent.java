/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.content;

import java.util.HashMap;
import java.util.Map;

/** Holds its extras; nothing is started. */
public class Intent {
    public static final String ACTION_MAIN = "android.intent.action.MAIN";
    private final Map<String, Object> extras = new HashMap<>();
    private String action;
    private ComponentName component;

    public Intent() {
    }

    public Intent(String action) {
        this.action = action;
    }

    public Intent(String action, android.net.Uri uri) {
        this(action);
    }

    public Intent(Context c, Class<?> type) {
    }

    public String getAction() {
        return action;
    }

    public Intent setAction(String a) {
        action = a;
        return this;
    }

    public Intent addFlags(int f) {
        return this;
    }

    public Intent setFlags(int f) {
        return this;
    }

    public Intent addCategory(String c) {
        return this;
    }

    public Intent setPackage(String p) {
        return this;
    }

    public Intent setComponent(ComponentName c) {
        component = c;
        return this;
    }

    public ComponentName getComponent() {
        return component;
    }

    public Intent putExtra(String k, String v) {
        extras.put(k, v);
        return this;
    }

    public Intent putExtra(String k, boolean v) {
        extras.put(k, v);
        return this;
    }

    public Intent putExtra(String k, int v) {
        extras.put(k, v);
        return this;
    }

    public boolean hasExtra(String k) {
        return extras.containsKey(k);
    }

    public String getStringExtra(String k) {
        return (String) extras.get(k);
    }

    public boolean getBooleanExtra(String k, boolean other) {
        return (Boolean) extras.getOrDefault(k, other);
    }

    public int getIntExtra(String k, int other) {
        return (Integer) extras.getOrDefault(k, other);
    }
}
