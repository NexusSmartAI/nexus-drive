/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.content.pm;

public class ResolveInfo {
    public ActivityInfo activityInfo;
    public CharSequence nonLocalizedLabel;

    public CharSequence loadLabel(PackageManager pm) {
        return nonLocalizedLabel;
    }
}
