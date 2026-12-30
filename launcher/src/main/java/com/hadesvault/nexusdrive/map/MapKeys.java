/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.Key;

/** Settings of the map. */
final class MapKeys {
    enum Source {
        NONE,
        /** Loaded from the map server, in the app's own folder. There may be several; REGION is the one in use. */
        DOWNLOADED,
        /** Copied from a place that cannot be read directly, in the app's own folder. */
        COPIED,
        /** A file that stays where the user has it, for example on a memory card. */
        PICKED
    }

    enum Orientation { HEADING_UP, NORTH_UP }

    static final Key<Source> SOURCE = Key.choice("map.source", Source.NONE);
    /** Path of the downloaded map on the server, for its name in the settings. */
    static final Key<String> REGION = Key.text("map.region", "", 200);
    /** Load the map of the country by itself. */
    static final Key<Boolean> AUTO = Key.bool("map.auto", true);
    /** The map that the user has stopped or deleted: it does not come again by itself. */
    static final Key<String> NOT_WANTED = Key.text("map.not_wanted", "", 200);
    /** PendingMap.mark() of the file that came complete and could not be used. */
    static final Key<String> UNREADABLE = Key.text("map.unreadable", "", 240);
    static final Key<String> PICKED_URI = Key.text("map.picked_uri", "", 4000);
    /** Load missing parts of the map from openstreetmap.org. Off: only what is already saved is shown. */
    static final Key<Boolean> ONLINE = Key.bool("map.online", true);
    static final Key<Orientation> ORIENTATION = Key.choice("map.orientation", Orientation.HEADING_UP);
    static final Key<String> NAVIGATION_APP = Key.text("map.navigation_app", "", 300);

    /** The last view, in thousandths of a degree (about 100 m). LAST_NONE when there is none. */
    static final long LAST_NONE = 999_999;
    static final Key<Long> LAST_LATITUDE = Key.number("map.last_latitude", LAST_NONE, -90_000, LAST_NONE);
    static final Key<Long> LAST_LONGITUDE = Key.number("map.last_longitude", LAST_NONE, -180_000, LAST_NONE);
    static final Key<Long> LAST_ZOOM = Key.number("map.last_zoom", 160, 40, 190);

    private MapKeys() {
    }
}
