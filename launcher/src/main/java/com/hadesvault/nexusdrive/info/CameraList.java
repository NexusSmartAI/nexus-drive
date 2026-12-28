/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.util.Size;

import java.util.ArrayList;
import java.util.List;

/** The cameras that Android really offers to apps. Only reads their descriptions; opens nothing. */
final class CameraList {
    static final class Entry {
        final String id;
        /** CameraCharacteristics.LENS_FACING, or -1. */
        final int facing;

        Entry(String id, int facing) {
            this.id = id;
            this.facing = facing;
        }
    }

    private CameraList() {
    }

    /** May block for a while on some players: call it in the background. */
    static List<Entry> read(Context c) {
        List<Entry> out = new ArrayList<>();
        CameraManager m = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
        if (m == null) return out;
        String[] ids;
        try {
            ids = m.getCameraIdList();
        } catch (CameraAccessException | RuntimeException e) {
            return out;
        }
        for (String id : ids) {
            try {
                CameraCharacteristics k = m.getCameraCharacteristics(id);
                if (sizes(k).isEmpty()) continue;
                Integer facing = k.get(CameraCharacteristics.LENS_FACING);
                out.add(new Entry(id, facing == null ? -1 : facing));
            } catch (CameraAccessException | RuntimeException e) {
                // A camera that cannot even be described cannot be used. The others still can.
            }
        }
        return out;
    }

    static List<int[]> sizes(CameraCharacteristics k) {
        List<int[]> out = new ArrayList<>();
        StreamConfigurationMap map = k.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        Size[] all = map == null ? null : map.getOutputSizes(SurfaceTexture.class);
        if (all == null) return out;
        for (Size s : all) out.add(new int[]{s.getWidth(), s.getHeight()});
        return out;
    }
}
