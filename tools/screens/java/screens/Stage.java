/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package screens;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** One pretended player: its screen, its clock and its only thread. */
public final class Stage {
    public static final Thread MAIN = Thread.currentThread();
    /** How far the clock goes on before a picture. */
    private static final long SETTLE_MS = 1500;
    public static int width = 1280;
    public static int height = 720;
    public static float density = 1;
    /** Whether apps have every permission that they ask for. */
    public static boolean allowed = true;
    public static final List<Dialog> dialogs = new ArrayList<>();

    private static final class Task {
        Object key;
        Runnable run;
        long at;
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static long time = 100_000;
    private static Application app;
    private static File folder;
    private static PackageManager packages = new Packages();

    private Stage() {
    }

    /** A player that has just been switched on, with nothing stored. */
    public static void fresh(int w, int h, float d) throws Exception {
        width = w;
        height = h;
        density = d;
        allowed = true;
        dialogs.clear();
        synchronized (TASKS) {
            TASKS.clear();
        }
        Prefs.clear();
        Context.fresh();
        app = null;
        packages = new Packages();
        folder = Files.createTempDirectory("nexus-screens").toFile();
        folder.deleteOnExit();
    }

    public static PackageManager packages() {
        return packages;
    }

    public static void packages(PackageManager p) {
        packages = p;
    }

    public static File folder(String name) {
        File f = new File(folder, name);
        f.mkdirs();
        return f;
    }

    /** The real application object, with all of its parts. */
    public static Application app() {
        if (app == null) {
            try {
                app = (Application) Class.forName("com.hadesvault.nexusdrive.core.NexusApp").getConstructor().newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            app.onCreate();
        }
        return app;
    }

    // ---- Clock and thread

    public static long now() {
        return time;
    }

    public static void later(Object key, Runnable r, long ms) {
        Task t = new Task();
        t.key = key;
        t.run = r;
        t.at = time + Math.max(0, ms);
        synchronized (TASKS) {
            TASKS.add(t);
        }
    }

    public static void forget(Object key) {
        synchronized (TASKS) {
            TASKS.removeIf(t -> t.key == key);
        }
    }

    /** Runs everything that is due until the clock has gone on so far, and waits for the threads in the background. */
    public static void run(long ms) throws InterruptedException {
        long end = time + ms;
        int quiet = 0;
        while (true) {
            Task next = null;
            synchronized (TASKS) {
                for (Task t : TASKS) if (next == null || t.at < next.at) next = t;
                if (next != null && next.at > (quiet < 3 ? time : end)) next = null;
                if (next != null) TASKS.remove(next);
            }
            if (next != null) {
                time = Math.max(time, next.at);
                next.run.run();
                quiet = 0;
            } else if (quiet >= 3) {
                time = end;
                return;
            } else {
                Thread.sleep(5);
                if (!busy()) quiet++;
            }
        }
    }

    private static boolean busy() {
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            if (t.getName().startsWith("nexusdrive") && t.getState() == Thread.State.RUNNABLE) return true;
        }
        return false;
    }

    // ---- Pictures

    /** One view that fills the screen. */
    public static BufferedImage view(Function<Activity, View> make) throws Exception {
        Activity a = new Activity();
        a.setContentView(make.apply(a));
        return picture(a);
    }

    /** A real activity as after its start. */
    public static <T extends Activity> T start(Class<T> type, Intent intent) throws Exception {
        T a = type.getDeclaredConstructor().newInstance();
        if (intent != null) a.setIntent(intent);
        call(a, "attachBaseContext", new Class<?>[]{android.content.Context.class}, app());
        call(a, "onCreate", new Class<?>[]{Bundle.class}, new Object[]{null});
        call(a, "onStart", new Class<?>[0]);
        call(a, "onResume", new Class<?>[0]);
        call(a, "onWindowFocusChanged", new Class<?>[]{boolean.class}, true);
        return a;
    }

    private static void call(Object o, String name, Class<?>[] types, Object... values) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(name, types);
                m.setAccessible(true);
                m.invoke(o, values);
                return;
            } catch (NoSuchMethodException e) {
                // The parent has it.
            }
        }
        throw new NoSuchMethodException(name);
    }

    /** Lets everything come to rest and draws the activity, and above it the dialogs. */
    public static BufferedImage picture(Activity a) throws Exception {
        View decor = a.getWindow().getDecorView();
        for (int i = 0; i < 4; i++) {
            place(decor, width, height);
            decor.draw(new Canvas(Bitmap.createBitmap(1, 1, null)));
            listeners(decor);
            run(SETTLE_MS / 4);
        }
        for (Dialog d : new ArrayList<>(dialogs)) {
            for (int i = 0; i < 2; i++) {
                window(d);
                run(SETTLE_MS / 4);
            }
        }
        place(decor, width, height);
        Bitmap b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF000000);
        decor.draw(c);
        for (Dialog d : dialogs) {
            c.drawColor(0x99000000);
            Rect r = window(d);
            c.save();
            c.translate(r.left, r.top);
            d.getWindow().getDecorView().draw(c);
            c.restore();
        }
        return b.image();
    }

    /** The next picture of a film: the clock goes on so far, and nothing else is waited for. */
    public static BufferedImage next(Activity a, long ms) throws Exception {
        View decor = a.getWindow().getDecorView();
        place(decor, width, height);
        listeners(decor);
        run(ms);
        place(decor, width, height);
        Bitmap b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF000000);
        decor.draw(c);
        return b.image();
    }

    private static void place(View v, int w, int h) {
        View.place(v, View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
    }

    private static Rect window(Dialog d) {
        View v = d.getWindow().getDecorView();
        WindowManager.LayoutParams p = d.getWindow().getAttributes();
        View content = ((ViewGroup) v).getChildAt(0);
        if (content != null && p.width < 0) content.getLayoutParams().width = p.width == -1 ? -1 : content.getLayoutParams().width;
        View.place(v, size(p.width, width), size(p.height, height));
        Rect r = new Rect();
        Gravity.apply(p.gravity == 0 ? Gravity.CENTER : p.gravity, v.getMeasuredWidth(), v.getMeasuredHeight(), new Rect(0, 0, width, height), r);
        return r;
    }

    private static int size(int wanted, int room) {
        if (wanted > 0) return View.MeasureSpec.makeMeasureSpec(wanted, View.MeasureSpec.EXACTLY);
        return View.MeasureSpec.makeMeasureSpec(room, wanted == -1 ? View.MeasureSpec.EXACTLY : View.MeasureSpec.AT_MOST);
    }

    private static void listeners(View v) {
        for (var l : new ArrayList<>(v.getViewTreeObserver().draws)) l.onDraw();
        if (!(v instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) listeners(((ViewGroup) v).getChildAt(i));
    }

    /** The first view of a class below another one, for touching it from a list of pictures. */
    public static <T> T find(View in, Class<T> type) {
        if (type.isInstance(in)) return type.cast(in);
        if (!(in instanceof ViewGroup)) return null;
        for (int i = 0; i < ((ViewGroup) in).getChildCount(); i++) {
            T t = find(((ViewGroup) in).getChildAt(i), type);
            if (t != null) return t;
        }
        return null;
    }

    /** The view that shows exactly this text, or null. */
    public static View text(View in, String text) {
        if (in instanceof android.widget.TextView && text.contentEquals(((android.widget.TextView) in).getText())) return in;
        if (!(in instanceof ViewGroup)) return null;
        for (int i = 0; i < ((ViewGroup) in).getChildCount(); i++) {
            View v = text(((ViewGroup) in).getChildAt(i), text);
            if (v != null) return v;
        }
        return null;
    }
}
