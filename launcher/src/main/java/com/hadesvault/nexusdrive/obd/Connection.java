/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.io.IOException;
import java.io.InputStream;

/** A line to the adapter. It hands out only the gate for sending, never the raw stream. */
interface Connection {
    /** Blocks until connected. close() from another thread ends it with an IOException. */
    void connect() throws IOException;

    InputStream input() throws IOException;

    ObdGate gate() throws IOException;

    /** Any thread, any number of times, never throws. */
    void close();
}
