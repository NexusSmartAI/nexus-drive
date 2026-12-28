/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.service.notification.NotificationListenerService;

/**
 * Android gives access to media sessions only to an app with an enabled notification listener.
 * This class exists for that reason alone: it never reads a notification. It also ends its connection as soon as
 * Android makes it, so notifications are not even delivered. The permission itself stays.
 */
public final class MediaAccessService extends NotificationListenerService {
    @Override
    public void onListenerConnected() {
        try {
            requestUnbind();
        } catch (RuntimeException ignored) {
            // Then the connection simply stays, and nothing reads from it.
        }
    }
}
