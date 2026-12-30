/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.radar.core.around.Traffic;
import com.hadesvault.radar.core.around.TrafficSide;

/** Tells Radar on which side of the road one drives, as soon as the map has found the country. Radar reads it in its own process. */
final class RadarTraffic {
    private RadarTraffic() {
    }

    /** Main thread, once for each start of home. */
    static void follow(Core core) {
        Runnable tell = () -> {
            Traffic side = of(core.settings().get(CoreKeys.TRAFFIC));
            core.exec().io(() -> TrafficSide.tell(core.app(), side));
        };
        core.settings().listen(CoreKeys.TRAFFIC, tell);
        tell.run();
    }

    static Traffic of(CoreKeys.Traffic side) {
        return side == CoreKeys.Traffic.LEFT ? Traffic.LEFT_HAND : side == CoreKeys.Traffic.RIGHT ? Traffic.RIGHT_HAND : Traffic.UNKNOWN;
    }
}
