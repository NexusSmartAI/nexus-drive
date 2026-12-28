/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.FactSource;
import com.hadesvault.nexusdrive.core.Registry;

import java.util.Collections;
import java.util.Map;
import java.util.function.Consumer;

/** Offers the state of the link, and what adapter and car tell about themselves, to other parts. Only reads. */
final class ObdFacts implements FactSource {
    private static final long LIMIT_MS = 60_000;

    private final Registry registry;

    ObdFacts(Registry registry) {
        this.registry = registry;
    }

    @Override
    public Map<String, Object> now() {
        return ObdLink.present();
    }

    /** Keeps the link open until the answer is there. */
    @Override
    public Cancel ask(Consumer<Map<String, Object>> done) {
        Core core = registry.core();
        ObdLink link = ObdLink.get(core);
        Cancel[] open = {Cancel.NONE, Cancel.NONE};
        Cancel all = () -> {
            open[0].cancel();
            open[1].cancel();
            link.cancel(LinkRunner.Task.CAR_FACTS);
        };
        open[0] = link.watch(PollScheduler.Rate.WIDGET, () -> {
            Map<String, Object> facts = link.board().facts();
            if (facts == null) return;
            all.cancel();
            done.accept(facts);
        });
        open[1] = core.exec().later(LIMIT_MS, () -> {
            all.cancel();
            done.accept(Collections.emptyMap());
        });
        link.request(LinkRunner.Task.CAR_FACTS);
        return all;
    }
}
