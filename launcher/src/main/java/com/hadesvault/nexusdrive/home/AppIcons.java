/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.ActivityManager;
import android.content.ComponentCallbacks2;
import android.content.ComponentName;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.widget.ImageView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.io.IOException;
import java.util.concurrent.RejectedExecutionException;

/** Icons of apps, drawn once at the size we show them and kept in a small cache. Main thread only. */
final class AppIcons {
    static final int SIZE_DP = 52;
    private static final int AT_ONCE = 2;
    /** About a hundred icons at one pixel for each dp; more than any screen shows. */
    private static final int MOST_MB = 4;
    private static LruCache<String, Bitmap> cache;
    private static LoadQueue queue;

    private AppIcons() {
    }

    /**
     * Puts the icon of an app into a view, at once or a little later. Cancel it when the view gets another app.
     * Until then, or when the app has no usable icon, a neutral picture is shown.
     */
    static Cancel into(ImageView view, String component, Core core, Palette palette) {
        return into(view, component, core, palette, SIZE_DP);
    }

    /** @param dp the icon is made for this size */
    static Cancel into(ImageView view, String component, Core core, Palette palette, int dp) {
        LruCache<String, Bitmap> icons = cache(core.app());
        String key = dp == SIZE_DP ? component : component + "@" + dp;
        Bitmap ready = icons.get(key);
        if (ready != null) {
            show(view, ready);
            return Cancel.NONE;
        }
        view.setImageResource(R.drawable.home_app);
        view.setImageTintList(ColorStateList.valueOf(palette.textDim));
        int size = Ui.dp(core.app(), dp);
        if (queue == null) queue = new LoadQueue(AT_ONCE, core.exec()::later);
        return queue.add(answer -> core.exec().load(() -> draw(core.app(), component, size), bitmap -> {
            icons.put(key, bitmap);
            show(view, bitmap);
            answer.accept(true);
        }, e -> {
            // When there was no room for the work it is tried again; otherwise the neutral picture stays.
            answer.accept(!(e instanceof RejectedExecutionException));
        }));
    }

    static void trim(int level) {
        if (cache == null) return;
        // Views on the screen keep their own reference, so nothing visible gets lost.
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
                || level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
            cache.evictAll();
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            cache.trimToSize(cache.maxSize() / 2);
        }
    }

    /** The app was changed: its icon may be a new one. */
    static void forget(String packageName) {
        if (cache == null) return;
        for (String component : cache.snapshot().keySet()) {
            if (component.startsWith(packageName + "/")) cache.remove(component);
        }
    }

    private static void show(ImageView view, Bitmap bitmap) {
        view.setImageTintList(null);
        view.setImageBitmap(bitmap);
    }

    private static LruCache<String, Bitmap> cache(Context context) {
        if (cache == null) {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            int mb = am == null ? 64 : am.getMemoryClass();
            cache = new LruCache<>(Math.max(1, Math.min(MOST_MB, mb / 40)) << 20) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };
        }
        return cache;
    }

    private static Bitmap draw(Context context, String component, int size) throws Exception {
        ComponentName name = ComponentName.unflattenFromString(component);
        if (name == null) throw new IOException("component");
        try {
            Drawable d = context.getPackageManager().getActivityIcon(name);
            Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            int w = d.getIntrinsicWidth();
            int h = d.getIntrinsicHeight();
            int width = size;
            int height = size;
            if (w > 0 && h > 0) {
                if (w > h) height = Math.max(1, Math.round((float) size * h / w));
                else width = Math.max(1, Math.round((float) size * w / h));
            }
            int x = (size - width) / 2;
            int y = (size - height) / 2;
            d.setBounds(x, y, x + width, y + height);
            d.draw(new Canvas(b));
            return b;
        } catch (OutOfMemoryError e) {
            throw new IOException("icon too large");
        }
    }
}
