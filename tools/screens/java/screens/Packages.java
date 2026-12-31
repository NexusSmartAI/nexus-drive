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

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Theme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Made up apps, each with one screen named ".Main" and an icon of our own: a sign, or its first letter. */
public final class Packages extends PackageManager {
    private final Map<String, String> apps = new LinkedHashMap<>();

    public Packages() {
        String[] names = {"Music", "Messages", "Phone", "Car data", "Radio", "Navigation", "Video", "Files", "Browser", "Weather", "Tyres", "Dash cam",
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
        return apps.containsKey(name) ? new Intent(Intent.ACTION_MAIN).setComponent(new ComponentName(name, name + ".Main")) : null;
    }

    @Override
    public Drawable getActivityIcon(ComponentName c) {
        return getApplicationIcon(c.getPackageName());
    }

    @Override
    public Drawable getApplicationIcon(String name) {
        String label = apps.getOrDefault(name, "?");
        if (label.equals("Music")) return new Sign(0xFFF28AAE, 0xFFD9517F, NOTE, null);
        if (label.equals("Messages")) return new Sign(0xFF5FB0FF, 0xFF2C7BE5, null, BUBBLE);
        if (label.equals("Phone")) return new Sign(0xFF62D08A, 0xFF2FA45C, null, RECEIVER);
        if (label.equals("Car data")) return new Sign(0xFF8E9099, 0xFF5F6169, R.drawable.obd_gauge);
        return new Icon(label.charAt(0), new ArrayList<>(apps.keySet()).indexOf(name));
    }

    private static final String NOTE = "M-1.5 5.5V-9C0-5.5 6.5-5.5 5.5 1";
    /** Of the note. */
    private static final String HEAD = "M-8.6 5.8a3.9 3.2 0 1 1 7.8 0a3.9 3.2 0 1 1-7.8 0z";
    private static final String BUBBLE = "M-7-8.5H7a3 3 0 0 1 3 3V3a3 3 0 0 1-3 3H1.5L-3.5 10V6H-7a3 3 0 0 1-3-3V-5.5a3 3 0 0 1 3-3z";
    private static final String RECEIVER = "M-6.5-9.5c-3 1-4 4-2 8.5s6 8.5 10.5 10.5c4 1.5 6.5-1 7-3.5l-5-4-3 2c-3-1-5-4-6-6.5l3-2.5z";

    /** As the samples of the design draw it. */
    private static final class Sign extends Icon {
        private final int top;
        private final int bottom;
        private int res;
        private String line;
        private String area;

        Sign(int top, int bottom, int res) {
            super(' ', 0);
            this.top = top;
            this.bottom = bottom;
            this.res = res;
        }

        /** @param line and area are paths around the middle of 24 x 24 */
        Sign(int top, int bottom, String line, String area) {
            this(top, bottom, 0);
            this.line = line;
            this.area = area;
        }

        @Override
        public void draw(Canvas c) {
            float s = getBounds().width();
            // A full square, as many players show them. Corners, edge and shadow are the work of the rail.
            Material m = new Material(c, Palette.of(Theme.GRAPHITE), s / 54, Math.round(s), Math.round(s));
            m.rect(0, 0, s, s, 0, Material.down(0, s, top, bottom));
            if (res == 0) {
                c.save();
                c.translate(s / 2, s / 2);
                c.scale(s * 0.6f / 24, s * 0.6f / 24);
                if (line != null) m.line(Shapes.path(line), 2.4f, 0xFFFFFFFF);
                m.fill(Shapes.path(area == null ? HEAD : area), 0xFFFFFFFF);
                if (BUBBLE.equals(area)) m.line(Shapes.path("M-5.5-3.2H5.5M-5.5 1H1.5"), 2, bottom);
                c.restore();
                return;
            }
            Drawable d = Stage.app().getDrawable(res);
            int in = Math.round(s * 0.2f);
            d.setTint(0xFFFFFFFF);
            d.setBounds(in, in, Math.round(s) - in, Math.round(s) - in);
            d.draw(c);
        }
    }

    private static class Icon extends Drawable {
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
