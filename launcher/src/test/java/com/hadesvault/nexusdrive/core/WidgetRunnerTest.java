/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.View;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class WidgetRunnerTest {
    private final List<String> calls = new ArrayList<>();
    private final List<String> reports = new ArrayList<>();
    private final Registry registry = new Registry((tag, t) -> reports.add(tag));
    private String broken = "";
    private Runnable onShow = () -> { };

    private final class Probe implements Widget {
        private void call(String name) {
            calls.add(name);
            if (broken.equals(name)) throw new IllegalStateException();
        }

        @Override
        public View create(WidgetHost host) {
            call("create");
            return new View(null);
        }

        @Override
        public void show() {
            call("show");
            onShow.run();
        }

        @Override
        public void hide() {
            call("hide");
        }

        @Override
        public void trim(int level) {
            call("trim");
        }

        @Override
        public void destroy() {
            call("destroy");
        }

        @Override
        public void theme(Palette palette) {
            call("theme");
        }

        @Override
        public WidgetState state() {
            return WidgetState.of(WidgetState.Status.WAITING, "no_fix");
        }
    }

    private WidgetRunner make() {
        WidgetSpec spec = registry.widget("map");
        if (spec == null) {
            spec = new WidgetSpec(WidgetSpec.MAP, 1, 1, true, Probe::new);
            registry.widget(spec);
        }
        return registry.runner(spec);
    }

    @Test
    public void callsKeepTheirOrder() {
        WidgetRunner r = make();
        r.show();
        assertNotNull(r.create(null));
        r.hide();
        r.show();
        r.show();
        assertEquals("WAITING no_fix", registry.states().get("map").toString());
        r.destroy();
        r.destroy();
        r.show();
        assertEquals("[create, show, hide, destroy]", calls.toString());
        assertEquals("HIDDEN no_fix", registry.states().get("map").toString());
    }

    @Test
    public void aBrokenWidgetIsReleasedAndLeftAlone() {
        broken = "show";
        WidgetRunner r = make();
        r.create(null);
        r.show();
        assertTrue(r.failed());
        r.trim(1);
        r.show();
        r.destroy();
        assertEquals("[create, show, hide, destroy]", calls.toString());
        assertEquals("[widget_map]", reports.toString());
        assertEquals("FAILED", registry.states().get("map").toString());
        // "Try again" makes a new runner.
        broken = "";
        WidgetRunner again = make();
        assertNotNull(again.create(null));
        again.show();
        assertEquals(WidgetState.Status.WAITING, registry.states().get("map").status);
    }

    @Test
    public void aFaultInTheViewCountsAsAFailure() {
        WidgetRunner r = make();
        r.create(null);
        r.show();
        r.fail(new IllegalStateException());
        r.fail(new IllegalStateException());
        assertTrue(r.failed());
        r.destroy();
        assertEquals("[create, show, hide, destroy]", calls.toString());
        assertEquals("[widget_map]", reports.toString());
        assertEquals("FAILED", registry.states().get("map").toString());
    }

    /** A listener that answers at once fails through the guard of the host, inside show(). */
    @Test
    public void aFaultInsideACallIsToldOnceAndWhatCameAfterItIsReleased() {
        for (boolean alsoThrows : new boolean[]{false, true}) {
            calls.clear();
            reports.clear();
            WidgetRunner r = make();
            r.create(null);
            onShow = () -> {
                r.fail(new IllegalStateException());
                calls.add("goes_on");
                if (alsoThrows) throw new IllegalArgumentException();
            };
            r.show();
            assertTrue(r.failed());
            r.destroy();
            assertEquals("[create, show, hide, destroy, goes_on, hide]", calls.toString());
            assertEquals("[widget_map]", reports.toString());
        }
    }

    @Test
    public void failingCreateGivesNoView() {
        broken = "create";
        assertNull(make().create(null));
    }

    @Test
    public void oneBrokenModuleDoesNotStopTheNext() {
        registry.add("obd", r -> {
            throw new IllegalStateException();
        });
        registry.add("map", r -> r.widget(new WidgetSpec("map", 1, 1, true, Probe::new)));
        assertEquals("[module_obd]", reports.toString());
        assertEquals(1, registry.widgets().size());
        assertEquals(WidgetState.Status.NOT_CREATED, registry.states().get("map").status);
    }

    @Test
    public void trimReachesWidgetsAndCaches() {
        int[] level = {0};
        registry.cache(l -> level[0] = l);
        make().create(null);
        registry.trim(15);
        assertEquals(15, level[0]);
        assertEquals("[create, trim]", calls.toString());
    }

    @Test
    public void reportAcceptsNoFreeText() {
        Report r = new Report();
        r.source("obd", out -> {
            out.code("link", "VIN ABC123");
            out.code("state", "connected");
            out.number("replies", 7);
        });
        assertEquals("\n[obd]\nlink: not_a_code\nstate: connected\nreplies: 7\n", r.toString());
    }
}
