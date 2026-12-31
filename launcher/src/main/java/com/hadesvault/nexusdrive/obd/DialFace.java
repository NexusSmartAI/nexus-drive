/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.R;

/** How a value of the car looks on a small dial: its sign or a short word, and where its scale begins and ends. */
enum DialFace {
    COOLANT(R.drawable.obd_temperature, 0, 40, 136),
    OIL(0, R.string.frame_car_oil, 40, 136),
    INTAKE(0, R.string.frame_car_intake, -20, 80),
    OUTSIDE(0, R.string.frame_car_outside, -20, 50),
    CATALYST(0, R.string.frame_car_catalyst, 0, 1000),
    BATTERY(R.drawable.obd_battery, 0, 10, 16),
    TANK(R.drawable.obd_tank, 0, 0, 100),
    ENGINE(R.drawable.obd_gauge, 0, 0, 6400),
    SPEED(0, R.string.frame_car_speed, 0, 160),
    LOAD(0, R.string.frame_car_load, 0, 100),
    HYBRID(0, R.string.frame_car_hybrid, 0, 100),
    THROTTLE(0, R.string.frame_car_throttle, 0, 100),
    PEDAL(0, R.string.frame_car_pedal, 0, 100),
    AIR_PRESSURE(0, R.string.frame_car_air, 0, 255),
    FUEL_RATE(0, R.string.frame_car_fuel, 0, 30),
    AIR_FLOW(0, R.string.frame_car_air, 0, 300),
    PRESSURE(0, R.string.frame_car_pressure, 0, 255);

    /** 0 for a word. */
    final int sign;
    final int word;
    private final double from;
    private final double to;

    DialFace(int sign, int word, double from, double to) {
        this.sign = sign;
        this.word = word;
        this.from = from;
        this.to = to;
    }

    /** @return null when the value has only its own name, and no scale */
    static DialFace of(Metric m) {
        switch (m) {
            case COOLANT: return COOLANT;
            case OIL_TEMPERATURE: return OIL;
            case INTAKE_TEMPERATURE: return INTAKE;
            case OUTSIDE_TEMPERATURE: return OUTSIDE;
            case CATALYST: return CATALYST;
            case BATTERY:
            case MODULE_VOLTAGE: return BATTERY;
            case FUEL_LEVEL: return TANK;
            case FUEL_RATE: return FUEL_RATE;
            case ENGINE_SPEED: return ENGINE;
            case SPEED: return SPEED;
            case LOAD:
            case LOAD_ABSOLUTE: return LOAD;
            case HYBRID_BATTERY: return HYBRID;
            case THROTTLE:
            case THROTTLE_RELATIVE: return THROTTLE;
            case PEDAL:
            case PEDAL_RELATIVE: return PEDAL;
            case AIR_FLOW: return AIR_FLOW;
            case AIR_PRESSURE: return AIR_PRESSURE;
            case INTAKE_PRESSURE: return PRESSURE;
            default: return null;
        }
    }

    /** @param value in metric units. @return share of the scale, or NaN when the value is unknown */
    float part(double value) {
        return Double.isNaN(value) ? Float.NaN : (float) Math.max(0, Math.min(1, (value - from) / (to - from)));
    }
}
