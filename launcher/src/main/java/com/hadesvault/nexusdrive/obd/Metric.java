/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Units;

/**
 * The live values that can be shown: how to ask for them and how to read the answer (service 01 of SAE J1979).
 * The id is what the settings store; do not change it.
 */
enum Metric {
    SPEED("speed", 0x0D, 1, Kind.SPEED, Pace.FAST, R.string.obd_m_speed, (a, b) -> a),
    ENGINE_SPEED("engine_speed", 0x0C, 2, Kind.RPM, Pace.FAST, R.string.obd_m_engine_speed, (a, b) -> word(a, b) / 4),
    LOAD("load", 0x04, 1, Kind.PERCENT, Pace.FAST, R.string.obd_m_load, (a, b) -> part(a)),
    COOLANT("coolant", 0x05, 1, Kind.TEMPERATURE, Pace.SLOW, R.string.obd_m_coolant, (a, b) -> a - 40),
    /** Measured by the adapter at the plug; the car is not asked. */
    BATTERY("battery", Metric.ADAPTER, 0, Kind.VOLT, Pace.NORMAL, R.string.obd_m_battery, (a, b) -> Double.NaN),
    HYBRID_BATTERY("hybrid_battery", 0x5B, 1, Kind.PERCENT, Pace.SLOW, R.string.obd_m_hybrid_battery,
            (a, b) -> part(a)),
    FUEL_LEVEL("fuel_level", 0x2F, 1, Kind.PERCENT, Pace.SLOW, R.string.obd_m_fuel_level, (a, b) -> part(a)),
    FUEL_RATE("fuel_rate", 0x5E, 2, Kind.LITRES_HOUR, Pace.NORMAL, R.string.obd_m_fuel_rate,
            (a, b) -> word(a, b) / 20),
    THROTTLE("throttle", 0x11, 1, Kind.PERCENT, Pace.FAST, R.string.obd_m_throttle, (a, b) -> part(a)),
    PEDAL("pedal", 0x49, 1, Kind.PERCENT, Pace.FAST, R.string.obd_m_pedal, (a, b) -> part(a)),
    PEDAL_RELATIVE("pedal_relative", 0x5A, 1, Kind.PERCENT, Pace.FAST, R.string.obd_m_pedal_relative,
            (a, b) -> part(a)),
    INTAKE_TEMPERATURE("intake_temperature", 0x0F, 1, Kind.TEMPERATURE, Pace.SLOW, R.string.obd_m_intake_temperature,
            (a, b) -> a - 40),
    OUTSIDE_TEMPERATURE("outside_temperature", 0x46, 1, Kind.TEMPERATURE, Pace.SLOW,
            R.string.obd_m_outside_temperature, (a, b) -> a - 40),
    OIL_TEMPERATURE("oil_temperature", 0x5C, 1, Kind.TEMPERATURE, Pace.SLOW, R.string.obd_m_oil_temperature,
            (a, b) -> a - 40),
    CATALYST("catalyst", 0x3C, 2, Kind.TEMPERATURE, Pace.SLOW, R.string.obd_m_catalyst,
            (a, b) -> word(a, b) / 10 - 40),
    AIR_FLOW("air_flow", 0x10, 2, Kind.GRAMS_SECOND, Pace.FAST, R.string.obd_m_air_flow, (a, b) -> word(a, b) / 100),
    INTAKE_PRESSURE("intake_pressure", 0x0B, 1, Kind.PRESSURE, Pace.FAST, R.string.obd_m_intake_pressure,
            (a, b) -> a),
    AIR_PRESSURE("air_pressure", 0x33, 1, Kind.PRESSURE, Pace.SLOW, R.string.obd_m_air_pressure, (a, b) -> a),
    FUEL_PRESSURE("fuel_pressure", 0x0A, 1, Kind.PRESSURE, Pace.NORMAL, R.string.obd_m_fuel_pressure,
            (a, b) -> a * 3),
    RAIL_PRESSURE("rail_pressure", 0x23, 2, Kind.PRESSURE, Pace.NORMAL, R.string.obd_m_rail_pressure,
            (a, b) -> word(a, b) * 10),
    IGNITION("ignition", 0x0E, 1, Kind.DEGREES, Pace.NORMAL, R.string.obd_m_ignition, (a, b) -> a / 2.0 - 64),
    TRIM_SHORT("trim_short", 0x06, 1, Kind.PERCENT_FINE, Pace.NORMAL, R.string.obd_m_trim_short, (a, b) -> trim(a)),
    TRIM_LONG("trim_long", 0x07, 1, Kind.PERCENT_FINE, Pace.SLOW, R.string.obd_m_trim_long, (a, b) -> trim(a)),
    TRIM_SHORT_2("trim_short_two", 0x08, 1, Kind.PERCENT_FINE, Pace.NORMAL, R.string.obd_m_trim_short_2,
            (a, b) -> trim(a)),
    TRIM_LONG_2("trim_long_two", 0x09, 1, Kind.PERCENT_FINE, Pace.SLOW, R.string.obd_m_trim_long_2,
            (a, b) -> trim(a)),
    LAMBDA("lambda", 0x44, 2, Kind.RATIO, Pace.NORMAL, R.string.obd_m_lambda, (a, b) -> word(a, b) * 2 / 65536),
    LOAD_ABSOLUTE("load_absolute", 0x43, 2, Kind.PERCENT, Pace.NORMAL, R.string.obd_m_load_absolute,
            (a, b) -> word(a, b) * 100 / 255),
    THROTTLE_RELATIVE("throttle_relative", 0x45, 1, Kind.PERCENT, Pace.NORMAL, R.string.obd_m_throttle_relative,
            (a, b) -> part(a)),
    EGR("egr", 0x2C, 1, Kind.PERCENT, Pace.NORMAL, R.string.obd_m_egr, (a, b) -> part(a)),
    PURGE("purge", 0x2E, 1, Kind.PERCENT, Pace.NORMAL, R.string.obd_m_purge, (a, b) -> part(a)),
    MODULE_VOLTAGE("module_voltage", 0x42, 2, Kind.VOLT, Pace.NORMAL, R.string.obd_m_module_voltage,
            (a, b) -> word(a, b) / 1000),
    TORQUE("torque", 0x62, 1, Kind.PERCENT, Pace.NORMAL, R.string.obd_m_torque, (a, b) -> a - 125),
    RUN_TIME("run_time", 0x1F, 2, Kind.DURATION, Pace.SLOW, R.string.obd_m_run_time, (a, b) -> word(a, b)),
    DISTANCE_WARNING("distance_warning", 0x21, 2, Kind.DISTANCE, Pace.SLOW, R.string.obd_m_distance_warning,
            (a, b) -> word(a, b)),
    DISTANCE_CLEARED("distance_cleared", 0x31, 2, Kind.DISTANCE, Pace.SLOW, R.string.obd_m_distance_cleared,
            (a, b) -> word(a, b)),
    WARM_UPS("warm_ups", 0x30, 1, Kind.COUNT, Pace.SLOW, R.string.obd_m_warm_ups, (a, b) -> a);

    /** Stands in place of a PID for the value that comes from the adapter. */
    static final int ADAPTER = -1;

    /** How quickly the value changes in real life. */
    enum Pace { FAST, NORMAL, SLOW }

    /** Unit, decimals and the smallest height of the graph, so that noise does not look like a mountain. */
    enum Kind {
        SPEED(0, 0, 20), TEMPERATURE(0, 0, 20), DISTANCE(0, 0, 10),
        RPM(R.string.obd_unit_rpm, 0, 1000), PERCENT(R.string.obd_unit_percent, 0, 20),
        PERCENT_FINE(R.string.obd_unit_percent, 1, 10), PRESSURE(R.string.obd_unit_kpa, 0, 20),
        GRAMS_SECOND(R.string.obd_unit_grams_second, 1, 5), VOLT(R.string.obd_unit_volt, 1, 2),
        DEGREES(R.string.obd_unit_degrees, 1, 10), LITRES_HOUR(R.string.obd_unit_litres_hour, 1, 2),
        RATIO(0, 2, 0.2), DURATION(R.string.obd_unit_minutes, 0, 10), COUNT(0, 0, 10);

        final int unitRes;
        final int decimals;
        final double leastSpan;

        Kind(int unitRes, int decimals, double leastSpan) {
            this.unitRes = unitRes;
            this.decimals = decimals;
            this.leastSpan = leastSpan;
        }
    }

    interface Formula {
        double of(int a, int b);
    }

    final String id;
    final int pid;
    final int bytes;
    final Kind kind;
    final Pace pace;
    final int titleRes;
    private final Formula formula;

    Metric(String id, int pid, int bytes, Kind kind, Pace pace, int titleRes, Formula formula) {
        this.id = id;
        this.pid = pid;
        this.bytes = bytes;
        this.kind = kind;
        this.pace = pace;
        this.titleRes = titleRes;
        this.formula = formula;
    }

    /** @return null when unknown */
    static Metric byId(String id) {
        for (Metric m : values()) {
            if (m.id.equals(id)) return m;
        }
        return null;
    }

    boolean fromAdapter() {
        return pid == ADAPTER;
    }

    /** The request to send. */
    String command() {
        return fromAdapter() ? "ATRV" : PidSet.command(pid);
    }

    /** @return the value in metric units, or NaN when the answer does not hold it */
    double read(Reply reply) {
        for (Reply.Message m : reply.messages) {
            if (m.length() >= 2 + bytes && m.at(0) == 0x41 && m.at(1) == pid) {
                return formula.of(m.at(2), bytes > 1 ? m.at(3) : 0);
            }
        }
        return Double.NaN;
    }

    /** The value in the unit that is shown. */
    double shown(double value, Units units) {
        switch (kind) {
            case SPEED: return units.speedValue(value / 3.6);
            case TEMPERATURE: return units.temperatureValue(value);
            case DURATION: return value / 60;
            default: return value;
        }
    }

    /** The number as text, without its unit; a dash when unknown. */
    String format(double value, Units units) {
        if (kind == Kind.DISTANCE) return units.distance(value * 1000);
        return Units.number(shown(value, units), kind.decimals);
    }

    /** String resource of the unit, or 0 for none. */
    int unitRes(double value, Units units) {
        switch (kind) {
            case SPEED: return units.speedLabel();
            case TEMPERATURE: return units.temperatureLabel();
            case DISTANCE: return units.distanceLabel(value * 1000);
            default: return kind.unitRes;
        }
    }

    private static double word(int a, int b) {
        return a * 256 + b;
    }

    private static double part(int a) {
        return a * 100 / 255.0;
    }

    private static double trim(int a) {
        return (a - 128) * 100 / 128.0;
    }
}
