/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.Font;
import java.io.File;

/** Two weights of the font that the tool names. */
public class Typeface {
    public static final int NORMAL = 0;
    public static final int BOLD = 1;
    static final Font[] FONTS = {read("Regular"), read("Medium")};
    public static final Typeface DEFAULT = new Typeface(0);
    public static final Typeface DEFAULT_BOLD = new Typeface(1);
    public static final Typeface SANS_SERIF = DEFAULT;
    public static final Typeface MONOSPACE = DEFAULT;

    final Font font;
    private final int weight;

    private Typeface(int weight) {
        this.weight = weight;
        font = FONTS[weight];
    }

    private static Font read(String weight) {
        File f = new File(System.getProperty("fonts", ""), "Roboto-" + weight + ".ttf");
        try {
            if (f.isFile()) return Font.createFont(Font.TRUETYPE_FONT, f);
        } catch (Exception e) {
            throw new IllegalStateException(f.getName(), e);
        }
        return new Font(Font.SANS_SERIF, weight.equals("Regular") ? Font.PLAIN : Font.BOLD, 1);
    }

    public static Typeface create(String family, int style) {
        return style == BOLD || family != null && family.contains("medium") ? DEFAULT_BOLD : DEFAULT;
    }

    public static Typeface create(Typeface family, int style) {
        return style == BOLD ? DEFAULT_BOLD : family == null ? DEFAULT : family;
    }

    public static Typeface create(Typeface family, int weight, boolean italic) {
        return weight >= 500 ? DEFAULT_BOLD : DEFAULT;
    }

    public int getStyle() {
        return weight;
    }

    public boolean isBold() {
        return weight == 1;
    }
}
