/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.Map;
import java.util.function.Consumer;

/** Read-only facts that a package offers to other parts. Main thread only. Values are numbers, texts, lists or maps. */
public interface FactSource {
    /** What is known at this moment. Asks nobody. */
    Map<String, Object> now();

    /**
     * Also asks for what is read only on request.
     *
     * @param done gets the answer once; empty when it did not come in time. Not called after cancel()
     */
    Cancel ask(Consumer<Map<String, Object>> done);
}
