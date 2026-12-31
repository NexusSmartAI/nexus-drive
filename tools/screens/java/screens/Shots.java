/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package screens;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/** Collects the pictures. Each part of the app has a class with "shots(Shots)" in its own package. */
public final class Shots {
    /** Makes one picture on a player that has just been started. */
    public interface Shot {
        BufferedImage draw() throws Exception;
    }

    private final File to;
    private final String wanted;
    private int failed;

    private Shots(File to, String wanted) {
        this.to = to;
        this.wanted = wanted;
    }

    /** At 1280x720. @param name such as "1-home"; a sample of this name is laid beside it */
    public void add(String name, Shot s) {
        add(name, 1280, 720, 1, s);
    }

    public void add(String name, int w, int h, float density, Shot s) {
        if (!name.matches(wanted)) return;
        File file = new File(to, name + ".png");
        // After a failure no old picture must look like a new one.
        file.delete();
        try {
            Stage.fresh(w, h, density);
            long from = System.nanoTime();
            ImageIO.write(s.draw(), "png", file);
            System.out.println(name + " " + (System.nanoTime() - from) / 1_000_000 + " ms");
        } catch (Throwable e) {
            failed++;
            System.out.println("FAILED " + name);
            e.printStackTrace(System.out);
        }
    }

    /** "only" is the pattern of the names. Arguments: folder for the pictures, R classes, res folders, classes with shots; lists with ";". */
    public static void main(String[] a) throws Exception {
        Res.read(a[1].split(";"), a[2].split(";"));
        Shots all = new Shots(new File(a[0]), System.getProperty("only"));
        for (String c : a[3].split(";")) {
            java.lang.reflect.Method m = Class.forName(c).getDeclaredMethod("shots", Shots.class);
            m.setAccessible(true);
            m.invoke(null, all);
        }
        System.exit(all.failed == 0 ? 0 : 1);
    }
}
