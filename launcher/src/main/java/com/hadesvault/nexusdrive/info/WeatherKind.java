/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.R;

/** The WMO weather codes in the few groups that a driver can tell apart at a glance. */
enum WeatherKind {
    CLEAR(R.string.info_sky_clear),
    PARTLY(R.string.info_sky_partly),
    CLOUDY(R.string.info_sky_cloudy),
    FOG(R.string.info_sky_fog),
    DRIZZLE(R.string.info_sky_drizzle),
    RAIN(R.string.info_sky_rain),
    HEAVY_RAIN(R.string.info_sky_heavy_rain),
    SNOW(R.string.info_sky_snow),
    THUNDER(R.string.info_sky_thunder),
    UNKNOWN(R.string.info_sky_unknown);

    final int text;

    WeatherKind(int text) {
        this.text = text;
    }

    static WeatherKind of(int code) {
        switch (code) {
            case 0:
            case 1:
                return CLEAR;
            case 2:
                return PARTLY;
            case 3:
                return CLOUDY;
            case 45:
            case 48:
                return FOG;
            case 51:
            case 53:
            case 55:
            case 56:
            case 57:
                return DRIZZLE;
            case 61:
            case 63:
            case 66:
            case 80:
            case 81:
                return RAIN;
            case 65:
            case 67:
            case 82:
                return HEAVY_RAIN;
            case 71:
            case 73:
            case 75:
            case 77:
            case 85:
            case 86:
                return SNOW;
            case 95:
            case 96:
            case 97:
            case 99:
                return THUNDER;
            default:
                return UNKNOWN;
        }
    }
}
