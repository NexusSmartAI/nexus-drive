/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.os.ParcelFileDescriptor;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;

import java.io.Closeable;
import java.io.IOException;

/**
 * A map file behind a file descriptor. It uses pread instead of a FileChannel, because a channel closes itself
 * for good when its thread is interrupted.
 */
final class FdBytes implements Bytes, Closeable {
    private final ParcelFileDescriptor fd;
    private final long size;

    FdBytes(ParcelFileDescriptor fd) throws IOException {
        this.fd = fd;
        long found = size(fd);
        if (found < 0) {
            fd.close();
            throw new MapFormatException("not_seekable");
        }
        size = found;
    }

    /** Size of a normal file that can be read at any place, or -1 for a pipe and the like. */
    static long size(ParcelFileDescriptor fd) {
        try {
            StructStat s = Os.fstat(fd.getFileDescriptor());
            if (!OsConstants.S_ISREG(s.st_mode)) return -1;
            Os.lseek(fd.getFileDescriptor(), 0, OsConstants.SEEK_CUR);
            return s.st_size;
        } catch (ErrnoException e) {
            return -1;
        }
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public void read(long at, byte[] to, int from, int count) throws IOException {
        if (at < 0 || count < 0 || at > size - count) throw new MapFormatException("truncated");
        int done = 0;
        while (done < count) {
            int n;
            try {
                n = Os.pread(fd.getFileDescriptor(), to, from + done, count - done, at + done);
            } catch (ErrnoException e) {
                if (e.errno == OsConstants.EINTR) continue;
                throw new IOException("read");
            }
            if (n <= 0) throw new IOException("read");
            done += n;
        }
    }

    @Override
    public void close() throws IOException {
        fd.close();
    }
}
