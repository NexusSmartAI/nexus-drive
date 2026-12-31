/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * All colours of the launcher, as ARGB values, one column for each theme. Two names with 0 and 1 are the upper and the lower
 * end of a gradient. Amber and red are only for warnings of Radar and real faults.
 */
public final class Palette {
    private static final Palette[] ALL = new Palette[Theme.values().length];

    public final Theme theme;

    // ---- Flat colours, for lists, messages and everything that is not baked into a picture

    /** Until the picture of the screen is ready, and behind the bars of Android. */
    public final int background;
    /** Tiles. */
    public final int surface;
    /** Keys and fields. */
    public final int raised;
    /** Behind the chosen answer. Its words are in the colour text: every other colour is too weak there. */
    public final int chosen;
    /** Thin lines. Not for text. */
    public final int line;
    /** Shapes that must be seen. Not for text. */
    public final int edge;
    public final int text;
    /** Labels and less important text. */
    public final int textDim;
    /** Arrows at the end of a line, ticks of a scale. Not for text. */
    public final int faint;
    /** The date and the signs of the connections: they stand on the ground without a tile. */
    public final int strip;
    /** Shapes that show a value or a choice. As text it is too dark, see accentText. */
    public final int accent;
    /** Text and signs in the accent colour. */
    public final int accentText;
    /** Text and signs on the main key. */
    public final int onAccent;
    /** Only for finished jobs in the settings. Never near Radar: nothing there may look like a promise. */
    public final int good;
    /** Text and signs of a warning. */
    public final int warning;
    public final int danger;

    // ---- The material

    /** The plain ground, and in themes with a landscape only its replacement in small pictures. */
    public final int ground0;
    public final int ground1;
    /** The landscape, or null for the plain ground. */
    public final Land land;
    public final int tile0;
    public final int tile1;
    /** The key that is chosen, for example "Radar" or "On". */
    public final int key0;
    public final int key1;
    /** Keys on the map. */
    public final int mapKey0;
    public final int mapKey1;
    /** The key for the one main thing, with a sign or a word in onAccent. */
    public final int main0;
    public final int main1;
    /** The key with a sign that is not a word: on the map, the tick, the own place. */
    public final int button0;
    public final int button1;
    /** Fields that lie lower than their tile. */
    public final int well0;
    public final int well1;
    /** The field behind the picture of Radar. */
    public final int screen0;
    public final int screen1;
    /** A soft area without an edge: the sign of the apps, "back". */
    public final int soft;
    /** The raised rings, the groove in them and the face of the speed. */
    public final int ring0;
    public final int ring1;
    public final int groove;
    public final int face0;
    public final int face1;
    /** The lit part of a ring or a bar. */
    public final int lit0;
    public final int lit1;
    /** The part of the speed ring that stays while a warning is lit. */
    public final int unlit;

    // ---- Drawings

    /** What a camera sees, in the drawings of the own car. Alpha belongs to the caller. Blue also in Teal, as Radar draws it. */
    public final int beam;
    /** The arc of a camera around the own car, and its lens. Four of them in the green-blue of Teal would read as if all were well. */
    public final int view0;
    public final int view1;
    public final int lens;
    public final int camera0;
    public final int camera1;
    /** Cars beside the own one. */
    public final int other0;
    public final int other1;
    public final int otherMiddle;
    public final int otherGlass;
    /** The own car: sides, middle, glass. The same in all themes. */
    public final int own0 = 0xFFF1F2F4;
    public final int own1 = 0xFFA9ABB1;
    public final int ownMiddle = 0xFFFFFFFF;
    public final int glass0 = 0xFF17181A;
    public final int glass1 = 0xFF4A4C52;
    /** Metal of a device: a phone, a screen. */
    public final int metal0;
    public final int metal1;
    /** Rim, spokes and hub of the steering wheel. */
    public final int rim0;
    public final int rim1;
    public final int spokes0;
    public final int spokes1;
    public final int hub0;
    public final int hub1;
    /** The body of the USB stick and its plug. */
    public final int stick0;
    public final int stick1;
    public final int plug0;
    public final int plug1;
    /** The small screen in the drawing of the player settings. */
    public final int panel0;
    public final int panel1;
    public final int cloud0 = 0xFFFFFFFF;
    public final int cloud1 = 0xFFBFC3CB;
    /** Yellow and not amber: that is a warning. */
    public final int sun0 = 0xFFFFE08A;
    public final int sun1 = 0xFFF7C843;
    public final int moon0 = 0xFFF6EBC2;
    public final int moon1 = 0xFFDCCB8C;

    // ---- Warnings, the same in all themes

    /** Ring and plate of "Careful". */
    public final int warn0 = 0xFFFFC867;
    public final int warn1 = 0xFFF5A524;
    public final int onWarn = 0xFF231600;
    /** Ring and plate of "Danger". */
    public final int danger0 = 0xFFFF8A7E;
    public final int danger1 = 0xFFF0554A;
    public final int onDanger = 0xFF240300;

    // ---- Map

    public final int mapLand;
    public final int mapBlock;
    public final int mapWater;
    public final int mapPark;
    public final int mapMinor;
    public final int mapRoad;
    public final int mapLabel;
    public final int mapWaterLabel;
    public final int mapParkLabel;

    private Palette(Theme theme) {
        this.theme = theme;
        background = of(0xFF1B1B1D, 0xFF152130, 0xFF121F21);
        surface = of(0xFF303033, 0xFF2B3843, 0xFF263637);
        raised = of(0xFF3F3F43, 0xFF374650, 0xFF334647);
        chosen = of(0xFF505055, 0xFF4C5F6C, 0xFF445B5E);
        line = of(0xFF444448, 0xFF42505B, 0xFF3C4F50);
        edge = of(0xFF8A8A90, 0xFF93A2AD, 0xFF8AA3A0);
        text = of(0xFFF5F5F7, 0xFFF4F7F9, 0xFFF3F8F7);
        textDim = of(0xFFB4B4BA, 0xFFBBC7D0, 0xFFB5C8C5);
        faint = of(0xFF8A8A90, 0xFF93A2AD, 0xFF8AA3A0);
        strip = of(0xFFB4B4BA, 0xFFDCE5EB, 0xFFD8E7E4);
        accent = of(0xFF4A9BFF, 0xFF4A9BFF, 0xFF3CC0B4);
        accentText = of(0xFF6AB0FF, 0xFF74B6FF, 0xFF5FD3C8);
        onAccent = 0xFFFFFFFF;
        good = 0xFF7BD3A0;
        warning = 0xFFFFB340;
        danger = 0xFFFF938A;

        ground0 = of(0xFF212123, 0xFF1E2F40, 0xFF1A2B2E);
        ground1 = of(0xFF141416, 0xFF0B131B, 0xFF091213);
        land = theme == Theme.DUSK ? Land.DUSK : theme == Theme.TEAL ? Land.TEAL : null;
        tile0 = of(0xFF353538, 0xFF33434F, 0xFF2E4042);
        tile1 = of(0xFF2B2B2E, 0xFF222D37, 0xFF1E2B2C);
        key0 = of(0xFF55555A, 0xFF526674, 0xFF4A6265);
        key1 = of(0xFF4B4B50, 0xFF465763, 0xFF3E5456);
        mapKey0 = of(0xFF46464A, 0xFF405059, 0xFF3B4F4F);
        mapKey1 = of(0xFF38383C, 0xFF33414A, 0xFF2D3F40);
        main0 = of(0xFF2C7BE5, 0xFF2C7BE5, 0xFF1B837B);
        main1 = of(0xFF205BA8, 0xFF205BA8, 0xFF17655F);
        button0 = of(0xFF5FAAFF, 0xFF5FAAFF, 0xFF3DB5AA);
        button1 = of(0xFF2C7BE5, 0xFF2C7BE5, 0xFF1B837B);
        well0 = of(0xFF19191B, 0xFF151C23, 0xFF121C1D);
        well1 = of(0xFF1F1F21, 0xFF1A232B, 0xFF182324);
        screen0 = of(0xFF121214, 0xFF0F1419, 0xFF0E1515);
        screen1 = of(0xFF19191B, 0xFF161D23, 0xFF141D1E);
        soft = of(0x13FFFFFF, 0x24FFFFFF, 0x24FFFFFF);
        ring0 = of(0xFF505055, 0xFF4D5C68, 0xFF485D5F);
        ring1 = of(0xFF2C2C30, 0xFF27323B, 0xFF233233);
        groove = of(0xFF0F0F11, 0xFF0B1015, 0xFF0A1010);
        face0 = of(0xFF121214, 0xFF0F1419, 0xFF0E1515);
        face1 = of(0xFF1D1D20, 0xFF19222A, 0xFF172223);
        lit0 = of(0xFF6DB2FF, 0xFF6DB2FF, 0xFF6BDACF);
        lit1 = of(0xFF3588F4, 0xFF3588F4, 0xFF25A89D);
        unlit = of(0xFF5B5B60, 0xFF5C6B76, 0xFF556D6A);

        beam = of(0xFF6AB0FF, 0xFF6AB0FF, 0xFF6FA9D8);
        view0 = of(lit0, lit0, 0xFFA9D6F6);
        view1 = of(lit1, lit1, 0xFF6FB4E8);
        lens = of(accent, accent, 0xFF6FB4E8);
        camera0 = of(0xFF3A3A3E, 0xFF34414C, 0xFF2F4143);
        camera1 = of(0xFF1C1C1F, 0xFF172028, 0xFF141F21);
        other0 = of(0xFF7C7D83, 0xFF76828B, 0xFF748283);
        other1 = of(0xFF55565C, 0xFF505B64, 0xFF4E5B5B);
        otherMiddle = of(0xFF8D8E94, 0xFF87939C, 0xFF859394);
        otherGlass = of(0xFF2A2A2E, 0xFF222B33, 0xFF1F2A2B);
        metal0 = of(0xFF8B8C92, 0xFF82909B, 0xFF80908F);
        metal1 = of(0xFF5C5D63, 0xFF52606B, 0xFF516160);
        rim0 = of(0xFFE9E9EC, 0xFFE6EBEF, 0xFFE5ECEC);
        rim1 = of(0xFFB3B4BA, 0xFFA9B4BD, 0xFFA8B6B7);
        spokes0 = of(0xFF4B4B50, 0xFF46535D, 0xFF415253);
        spokes1 = of(0xFF323236, 0xFF2C3740, 0xFF293637);
        hub0 = of(0xFF6B6B71, 0xFF61727F, 0xFF5F7373);
        hub1 = of(0xFF4A4A4F, 0xFF3F4E5A, 0xFF3E4F4F);
        stick0 = of(0xFF5E5E64, 0xFF566572, 0xFF546666);
        stick1 = of(0xFF3E3E43, 0xFF36434E, 0xFF354444);
        plug0 = of(0xFFD7D8DD, 0xFFD3DBE1, 0xFFD2DCDC);
        plug1 = of(0xFF9A9BA2, 0xFF929FA9, 0xFF91A1A1);
        panel0 = of(0xFF2F2F33, 0xFF28333D, 0xFF273434);
        panel1 = of(0xFF222225, 0xFF1B242C, 0xFF1A2525);

        mapLand = of(0xFF232326, 0xFF1C252D, 0xFF182625);
        mapBlock = of(0xFF29292D, 0xFF222D36, 0xFF1E2F2E);
        mapWater = of(0xFF1D3548, 0xFF1B3D57, 0xFF1A4152);
        mapPark = of(0xFF24372D, 0xFF20382F, 0xFF1F463C);
        mapMinor = of(0xFF37373C, 0xFF303C46, 0xFF2B3E3C);
        mapRoad = of(0xFF4B4B51, 0xFF45535F, 0xFF3F5654);
        mapLabel = of(0xFFC9C9CF, 0xFFCAD4DB, 0xFFC8D6D3);
        mapWaterLabel = of(0xFF8DB9DA, 0xFF8DBDE0, 0xFF8FC0D2);
        mapParkLabel = of(0xFF93BBA0, 0xFF93BBA0, 0xFF98C4B2);
    }

    private int of(int graphite, int dusk, int teal) {
        return theme == Theme.DUSK ? dusk : theme == Theme.TEAL ? teal : graphite;
    }

    /** The same object each time, so that "has the theme changed" is a comparison of objects. */
    public static synchronized Palette of(Theme theme) {
        int i = theme.ordinal();
        if (ALL[i] == null) ALL[i] = new Palette(theme);
        return ALL[i];
    }

    /** The colours of the landscape behind the tiles. */
    public static final class Land {
        static final Land DUSK = new Land(new int[]{0xFF101B2B, 0xFF233B54, 0xFF46688A},
                new int[]{0xFF2B4560, 0xFF243C55, 0xFF1B3047, 0xFF132338, 0xFF0B1A28, 0xFF07121C},
                0xFF3F6284, 0xFF182C44, 0xFF9DC2DE, 0xFF27333E, 0xFF162531);
        static final Land TEAL = new Land(new int[]{0xFF0D1D21, 0xFF214145, 0xFF4D777D},
                new int[]{0xFF26464A, 0xFF203E43, 0xFF183135, 0xFF14282B, 0xFF0C191B, 0xFF071012},
                0xFF396268, 0xFF1A3236, 0xFFA0C5C8, 0xFF212F31, 0xFF152526);

        /** From the top of the screen down to the far mountains. */
        final int[] sky;
        /** From the far mountains to the near hills. */
        final int[] ridge;
        final int water0;
        final int water1;
        final int glow;
        /** Over the blurred landscape in a tile, at 58 %. */
        final int tint0;
        final int tint1;

        private Land(int[] sky, int[] ridge, int water0, int water1, int glow, int tint0, int tint1) {
            this.sky = sky;
            this.ridge = ridge;
            this.water0 = water0;
            this.water1 = water1;
            this.glow = glow;
            this.tint0 = tint0;
            this.tint1 = tint1;
        }
    }

    /** The same colour with another opacity, 0 to 255. */
    public static int alpha(int color, int alpha) {
        return (color & 0xFFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    /** The colour, seen through by this share more: 1 leaves it as it is, 0 makes it invisible. */
    public static int part(int color, float opacity) {
        return alpha(color, Math.round((color >>> 24) * opacity));
    }

    /** Between two opaque colours. 0 gives a, 1 gives b. */
    public static int mix(int a, int b, float share) {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int x = a >> shift & 0xFF;
            int y = b >> shift & 0xFF;
            out = out << 8 | Math.round(x + (y - x) * share);
        }
        return out;
    }

    /** WCAG contrast between two opaque colours, 1 to 21. */
    public static double contrast(int a, int b) {
        double x = luminance(a);
        double y = luminance(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    private static double luminance(int c) {
        return 0.2126 * channel(c >> 16) + 0.7152 * channel(c >> 8) + 0.0722 * channel(c);
    }

    private static double channel(int c) {
        double v = (c & 0xFF) / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
