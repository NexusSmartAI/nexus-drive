package com.hadesvault.nexusdrive.info;

/** Allows one start of Radar without a tap: when Radar is stopped at the first look after the start of the launcher. */
final class RadarStart {
    private boolean used;

    /** @return true once at most, and never after Radar has been seen running */
    boolean now(RadarSign sign) {
        if (used) return false;
        used = sign == RadarSign.STOPPED || sign == RadarSign.LIVE || sign == RadarSign.NO_PICTURE;
        return sign == RadarSign.STOPPED;
    }
}
