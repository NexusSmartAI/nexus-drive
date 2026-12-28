/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.io.IOException;

/** Connecting cannot work until the user has changed something. */
final class SetupException extends IOException {
    final Phase phase;

    SetupException(Phase phase) {
        super(phase.code());
        this.phase = phase;
    }
}
