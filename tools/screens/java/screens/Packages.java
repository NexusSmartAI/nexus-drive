/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package screens;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Made up apps, each with one screen named ".Main" and a plain coloured icon with its first letter. */
public final class Packages extends PackageManager {
    private final Map<String, String> apps = new LinkedHashMap<>();

    public Packages() {
        String[] names = {"Music", "Radio", "Phone link", "Navigation", "Video", "Files", "Browser", "Weather", "Tyres", "Dash cam",
                "Calculator", "Player settings"};
        for (String n : names) add("com.example." + n.toLowerCase().replace(' ', '_'), n);
    }

    public Packages add(String name, String label) {
        apps.put(name, label);
        return this;
    }

    @Override
    public PackageInfo getPackageInfo(String name, int flags) throws NameNotFoundException {
        PackageInfo p = new PackageInfo();
        p.packageName = name;
        p.versionName = "0.0.0";
        p.applicationInfo = getApplicationInfo(name, flags);
        return p;
    }

    @Override
    public ApplicationInfo getApplicationInfo(String name, int flags) throws NameNotFoundException {
        if (!apps.containsKey(name) && !name.equals("com.hadesvault.nexusdrive")) throw new NameNotFoundException(name);
        ApplicationInfo a = new ApplicationInfo();
        a.packageName = name;
        a.enabled = true;
        return a;
    }

    @Override
    public CharSequence getApplicationLabel(ApplicationInfo a) {
        return apps.get(a.packageName);
    }

    private ResolveInfo one(String name) {
        ResolveInfo r = new ResolveInfo();
        r.nonLocalizedLabel = apps.get(name);
        r.activityInfo = activity(name);
        return r;
    }

    private static ActivityInfo activity(String name) {
        ActivityInfo a = new ActivityInfo();
        a.packageName = name;
        a.name = name + ".Main";
        a.enabled = true;
        a.exported = true;
        a.applicationInfo = new ApplicationInfo();
        a.applicationInfo.packageName = name;
        a.applicationInfo.enabled = true;
        return a;
    }

    @Override
    public ActivityInfo getActivityInfo(ComponentName c, int flags) throws NameNotFoundException {
        getApplicationInfo(c.getPackageName(), flags);
        return activity(c.getPackageName());
    }

    @Override
    public List<ResolveInfo> queryIntentActivities(Intent i, int flags) {
        List<ResolveInfo> out = new ArrayList<>();
        if (Intent.ACTION_MAIN.equals(i.getAction())) for (String n : apps.keySet()) out.add(one(n));
        return out;
    }

    @Override
    public Intent getLaunchIntentForPackage(String name) {
        return apps.containsKey(name) ? new Intent(Intent.ACTION_MAIN) : null;
    }

    @Override
    public Drawable getActivityIcon(ComponentName c) {
        return getApplicationIcon(c.getPackageName());
    }

    @Override
    public Drawable getApplicationIcon(String name) {
        String label = apps.getOrDefault(name, "?");
        return new Icon(label.charAt(0), new ArrayList<>(apps.keySet()).indexOf(name));
    }

    private static final class Icon extends Drawable {
        private final char letter;
        private final float hue;

        Icon(char letter, int at) {
            this.letter = letter;
            hue = at * 0.13f + 0.5f;
        }

        @Override
        public void draw(Canvas c) {
            float s = getBounds().width();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new LinearGradient(0, 0, 0, s, java.awt.Color.HSBtoRGB(hue, 0.45f, 0.75f), java.awt.Color.HSBtoRGB(hue, 0.55f, 0.5f),
                    Shader.TileMode.CLAMP));
            c.drawRoundRect(0, 0, s, s, s * 0.235f, s * 0.235f, p);
            p.setShader(null);
            p.setColor(0xFFFFFFFF);
            p.setTextSize(s * 0.55f);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(String.valueOf(letter), s / 2, s * 0.69f, p);
        }

        @Override
        public void setAlpha(int a) {
        }

        @Override
        public void setColorFilter(ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return -3;
        }
    }
}
