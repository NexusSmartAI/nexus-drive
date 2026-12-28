/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Handle for something that can be stopped: a task, a timer or a listener. Calling it twice is harmless. */
public interface Cancel {
    Cancel NONE = () -> { };

    void cancel();
}
