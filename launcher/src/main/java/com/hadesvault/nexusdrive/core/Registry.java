/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Activity;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Everything the packages offer to each other. Filled once at start. Main thread only. */
public final class Registry {
    private final BiConsumer<String, Throwable> report;
    private final Map<String, WidgetSpec> widgets = new LinkedHashMap<>();
    private final Map<String, SettingsSection> sections = new LinkedHashMap<>();
    private final Map<String, DiagnosticsSource> diagnostics = new LinkedHashMap<>();
    private final Map<String, WidgetRunner> running = new LinkedHashMap<>();
    private final Map<String, WidgetState> lastStates = new LinkedHashMap<>();
    private final List<IntConsumer> caches = new ArrayList<>();
    private final List<HomeListener> homeListeners = new ArrayList<>();
    private final Map<String, FactSource> facts = new LinkedHashMap<>();
    private PositionSource position = PositionSource.NONE;
    private Supplier<byte[]> localAdapter = () -> null;

    private Core core;

    Registry(BiConsumer<String, Throwable> report) {
        this.report = report;
    }

    void attach(Core core) {
        this.core = core;
    }

    /** For a registered service that is called before it has seen a context. Not inside register(). */
    public Core core() {
        return core;
    }

    /** Lets a module register its parts. A fault in one module does not stop the others. */
    void add(String name, FeatureModule module) {
        try {
            module.register(this);
        } catch (RuntimeException | LinkageError e) {
            report.accept("module_" + name, e);
        }
    }

    public void widget(WidgetSpec spec) {
        if (widgets.putIfAbsent(spec.id, spec) != null) throw new IllegalStateException("widget registered twice");
    }

    public void settings(SettingsSection section) {
        if (sections.putIfAbsent(section.id(), section) != null) {
            throw new IllegalStateException("section registered twice");
        }
    }

    /** @param name lower case letters and underscore */
    public void diagnostics(String name, DiagnosticsSource source) {
        diagnostics.put(WidgetState.cleanCode(name), source);
    }

    public void position(PositionSource source) {
        position = source;
    }

    /**
     * For an adapter in the local network: a network that leads to it is not taken for the internet.
     *
     * @param address gives the bytes of the address, or null; called on any thread
     */
    public void localAdapter(Supplier<byte[]> address) {
        localAdapter = address;
    }

    byte[] localAdapter() {
        return localAdapter.get();
    }

    /** For a cache that outlives a widget. Called with the level of ComponentCallbacks2.onTrimMemory. */
    public void cache(IntConsumer trim) {
        caches.add(trim);
    }

    /** For a part that follows the home screen. A fault in it is reported and disturbs nothing else. */
    public void home(HomeListener listener) {
        homeListeners.add(listener);
    }

    List<HomeListener> homeListeners() {
        return homeListeners;
    }

    /** Called by home. */
    public void homeShown(Activity home) {
        for (HomeListener l : homeListeners) tell(() -> l.shown(home));
    }

    /** Called by home. */
    public void homeHidden(Activity home) {
        for (HomeListener l : homeListeners) tell(() -> l.hidden(home));
    }

    /** Called by home, before the key does what it always does. */
    public void homeKey(KeyEvent event) {
        for (HomeListener l : homeListeners) tell(() -> l.key(event));
    }

    private void tell(Runnable call) {
        try {
            call.run();
        } catch (RuntimeException e) {
            report.accept("home_listener", e);
        }
    }

    /** Offers read-only facts under a short name. */
    public void facts(String name, FactSource source) {
        facts.put(name, source);
    }

    /** The facts with this name, or null. */
    public FactSource facts(String name) {
        return facts.get(name);
    }

    /** All widgets, in the order of registration. */
    public Collection<WidgetSpec> widgets() {
        return Collections.unmodifiableCollection(widgets.values());
    }

    /** The widget with this ID, or null. */
    public WidgetSpec widget(String id) {
        return widgets.get(id);
    }

    /** All settings sections, sorted by order(). */
    public List<SettingsSection> sections() {
        List<SettingsSection> list = new ArrayList<>(sections.values());
        list.sort(Comparator.comparingInt(SettingsSection::order));
        return list;
    }

    /** The section with this ID, or null. */
    public SettingsSection section(String id) {
        return sections.get(id);
    }

    PositionSource position() {
        return position;
    }

    Map<String, DiagnosticsSource> diagnostics() {
        return diagnostics;
    }

    /** Makes the runner for a widget. Home destroys the old runner of the same widget first. */
    public WidgetRunner runner(WidgetSpec spec) {
        WidgetRunner[] self = new WidgetRunner[1];
        self[0] = new WidgetRunner(spec, report, last -> {
            lastStates.put(spec.id, last);
            running.remove(spec.id, self[0]);
        });
        running.put(spec.id, self[0]);
        return self[0];
    }

    /** The state of every widget, also of those that are not on the screen now. */
    public Map<String, WidgetState> states() {
        Map<String, WidgetState> out = new LinkedHashMap<>();
        for (String id : widgets.keySet()) {
            WidgetRunner r = running.get(id);
            WidgetState last = lastStates.get(id);
            if (r != null) out.put(id, r.state());
            else out.put(id, last != null ? last : WidgetState.of(WidgetState.Status.NOT_CREATED, ""));
        }
        return out;
    }

    void trim(int level) {
        for (WidgetRunner r : new ArrayList<>(running.values())) r.trim(level);
        for (IntConsumer c : caches) {
            try {
                c.accept(level);
            } catch (RuntimeException e) {
                report.accept("trim", e);
            }
        }
    }
}
