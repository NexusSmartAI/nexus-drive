/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.R;

/** Turns fault codes into sentences. */
final class MapTexts {
    private MapTexts() {
    }

    /** Why a map could not be opened. */
    static int open(String code) {
        switch (code) {
            case "not_found":
            case "read_failed":
            case "busy":
                return R.string.map_fault_missing;
            case "no_access":
                return R.string.map_fault_access;
            case "not_a_map":
                return R.string.map_fault_not_map;
            case "bad_version":
            case "bad_projection":
                return R.string.map_fault_version;
            case "wrong_size":
            case "truncated":
                return R.string.map_fault_incomplete;
            default:
                return R.string.map_fault_damaged;
        }
    }

    /** Why a download or copy failed. */
    static int transfer(String code) {
        switch (code) {
            case "no_space":
                return R.string.map_fault_space;
            case "no_size":
                return R.string.map_fault_no_size;
            case "too_large":
                return R.string.map_fault_large;
            case "busy":
                return R.string.map_fault_busy;
            case "transfer":
                return R.string.map_fault_transfer;
            default:
                return open(code);
        }
    }
}
