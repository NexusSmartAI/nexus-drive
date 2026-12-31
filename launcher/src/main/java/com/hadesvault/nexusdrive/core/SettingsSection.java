/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.List;

/** The settings of one package. The package supplies the rows; home draws them. */
public interface SettingsSection {
    /** Short and fixed, for example "map". Also used by WidgetHost.openSettings(). */
    String id();

    int titleRes();

    int iconRes();

    /** Place in the list. Home 0 to 99 and 900 up, map 100, camera 200, weather and speed 300, obd 400. */
    int order();

    /** The rows as they are now. Called each time the page is drawn or RowHost.refresh() was called. */
    List<Row> rows(RowHost host);

    /** Its tiles on the first page as they are now, or none. Called again after RowHost.refresh(), like rows(). */
    default List<SettingsTile> tiles(RowHost host) {
        return java.util.Collections.emptyList();
    }

    /** Whether it stands in the short list at once. What hardly anybody changes says no and follows after "More". */
    default boolean everyday() {
        return true;
    }

    /** Result of RowHost.startForResult(). The activity may have been created again in between. */
    default void onResult(RowHost host, int code, int resultCode, android.content.Intent data) {
    }

    /** Result of RowHost.requestPermissions(). */
    default void onPermissions(RowHost host, int code, boolean allGranted) {
    }

    /** The page is closed or hidden: stop anything the rows have started, such as a preview. */
    default void onLeave() {
    }

    /** No longer shown: the welcome page asks for all permissions with one button. Kept so that extensions still build. */
    default List<Row> firstRun(RowHost host) {
        return java.util.Collections.emptyList();
    }
}
