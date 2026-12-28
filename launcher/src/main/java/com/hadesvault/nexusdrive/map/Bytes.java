/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.io.IOException;

/** Random access to a map file, so that the reader does not depend on Android and tests can use memory. */
interface Bytes {
    long size();

    /** Fills exactly count bytes of to, starting at from, or throws. */
    void read(long at, byte[] to, int from, int count) throws IOException;
}
