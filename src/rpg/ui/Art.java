package rpg.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;

/**
 * All the pixel art. Small characters are drawn from text "sprites" (one
 * letter = one pixel colour). Bigger things (enemies, buildings) are drawn
 * with simple shapes, which still look pixelated once the screen is scaled up.
 *
 * Everything here is original art, so it's safe to use in your project.
 */
public final class Art {

    private Art() {
    }

    // ------------------------------------------------------------------
    // Text sprites
    // ------------------------------------------------------------------

    /**
     * A 16x16 person. Letters:
     *  k outline, h hair, s skin, e eyes, c clothes, y clasp/buttons, b boots
     */
    private static final String[] PERSON = {
        ".....kkkkkk.....",
        "....khhhhhhk....",
        "...khhhhhhhhk...",
        "...khsssssshk...",
        "...kssessessk...",
        "...kssssssssk...",
        "....kssssssk....",
        "...kcccccccck...",
        "..kccccyycccck..",
        "..kcccccccccck..",
        "..ksccccccccsk..",
        "...kcccccccck...",
        "...kcccccccck...",
        "....kbbkkbbk....",
        "...kbbbkkbbbk...",
        "...kkkk..kkkk...",
    };

    /** Colours for a person sprite: hair, skin, clothes, clasp, boots. */
    public static final class Palette {
        final Map<Character, Color> colors = new HashMap<>();

        public Palette(Color hair, Color skin, Color clothes, Color clasp, Color boots) {
            colors.put('k', new Color(26, 22, 38));
            colors.put('e', new Color(26, 22, 38));
            colors.put('h', hair);
            colors.put('s', skin);
            colors.put('c', clothes);
            colors.put('y', clasp);
            colors.put('b', boots);
        }
    }

    private static final Color SKIN = new Color(242, 199, 155);

    public static final Palette HERO = new Palette(new Color(107, 62, 38), SKIN,
            new Color(46, 139, 139), new Color(255, 210, 63), new Color(90, 58, 34));
    public static final Palette INNKEEPER = new Palette(new Color(200, 200, 205), SKIN,
            new Color(150, 40, 50), new Color(250, 250, 250), new Color(70, 45, 30));
    public static final Palette GUILDMASTER = new Palette(new Color(30, 30, 35), new Color(205, 150, 110),
            new Color(80, 85, 100), new Color(200, 160, 60), new Color(40, 40, 45));
    public static final Palette GRANDMA = new Palette(new Color(230, 230, 235), SKIN,
            new Color(140, 90, 170), new Color(255, 255, 255), new Color(80, 50, 40));
    public static final Palette GRANDPA = new Palette(new Color(180, 180, 185), SKIN,
            new Color(70, 120, 70), new Color(200, 170, 90), new Color(80, 50, 40));

    public static void sprite(Graphics2D g, String[] rows, Map<Character, Color> colors, int x, int y, int scale) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = 0; c < row.length(); c++) {
                Color col = colors.get(row.charAt(c));
                if (col != null) {
                    g.setColor(col);
                    g.fillRect(x + c * scale, y + r * scale, scale, scale);
                }
            }
        }
    }

    /** Draw a person. bob = small up/down step while walking. */
    public static void person(Graphics2D g, Palette p, int x, int y, int scale, int bob) {
        sprite(g, PERSON, p.colors, x, y - bob, scale);
    }

    // ------------------------------------------------------------------
    // Enemies (drawn in white like Undertale's battle sprites)
    // ------------------------------------------------------------------

    /** The forest monster: a round, thorny, grumpy ball. */
    public static void thornling(Graphics2D g, int cx, int cy, int t, boolean defending) {
        int y = cy + (int) Math.round(Math.sin(t * 0.08) * 2);

        // thorns
        g.setColor(Color.WHITE);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI * 2 / 12 + 0.26;
            int[] xs = {
                cx + (int) (Math.cos(a - 0.2) * 24), cx + (int) (Math.cos(a) * 36), cx + (int) (Math.cos(a + 0.2) * 24)
            };
            int[] ys = {
                y + (int) (Math.sin(a - 0.2) * 20), y + (int) (Math.sin(a) * 30), y + (int) (Math.sin(a + 0.2) * 20)
            };
            g.fillPolygon(xs, ys, 3);
        }
        // body
        g.fillOval(cx - 28, y - 24, 56, 48);
        g.setColor(Color.BLACK);
        g.drawOval(cx - 25, y - 21, 50, 42);
        // angry brows + eyes
        g.fillRect(cx - 15, y - 12, 9, 2);
        g.fillRect(cx + 6, y - 12, 9, 2);
        g.fillOval(cx - 13, y - 8, 7, 9);
        g.fillOval(cx + 6, y - 8, 7, 9);
        g.setColor(Color.WHITE);
        g.fillRect(cx - 11, y - 6, 2, 2);
        g.fillRect(cx + 8, y - 6, 2, 2);
        // zigzag mouth
        g.setColor(Color.BLACK);
        for (int i = 0; i < 6; i++) {
            int mx = cx - 9 + i * 3;
            g.drawLine(mx, y + 8 + (i % 2) * 2, mx + 3, y + 8 + ((i + 1) % 2) * 2);
        }
        // leaf
        g.setColor(new Color(90, 200, 90));
        g.fillOval(cx - 2, y - 36, 12, 7);
        g.setColor(Color.WHITE);
        g.fillRect(cx - 1, y - 31, 2, 8);

        if (defending) {
            shield(g, cx + 32, y + 12);
        }
    }

    /** The boss: a floating king with a hollow face and a golden crown. */
    public static void hollowKing(Graphics2D g, int cx, int cy, int t, boolean defending, boolean angry) {
        hollowKing(g, cx, cy, t, defending, angry, true);
    }

    public static void hollowKing(Graphics2D g, int cx, int cy, int t, boolean defending, boolean angry,
                                  boolean crowned) {
        int y = cy + (int) Math.round(Math.sin(t * 0.05) * 3);

        // cape / robe
        g.setColor(new Color(70, 40, 110));
        g.fillPolygon(new int[] {cx - 34, cx + 34, cx + 18, cx - 18},
                new int[] {y + 44, y + 44, y - 4, y - 4}, 4);
        g.setColor(Color.WHITE);
        g.drawPolygon(new int[] {cx - 34, cx + 34, cx + 18, cx - 18},
                new int[] {y + 44, y + 44, y - 4, y - 4}, 4);
        // robe trim + belt
        g.fillRect(cx - 2, y - 2, 4, 46);
        g.fillRect(cx - 22, y + 18, 44, 3);
        // collar
        g.fillPolygon(new int[] {cx - 20, cx + 20, cx}, new int[] {y - 4, y - 4, y + 8}, 3);

        // hands
        g.fillRect(cx - 34, y + 12, 7, 6);
        g.fillRect(cx + 27, y + 12, 7, 6);

        // scepter
        g.drawLine(cx + 38, y - 22, cx + 38, y + 40);
        g.drawLine(cx + 39, y - 22, cx + 39, y + 40);
        g.setColor(Ui.YELLOW);
        g.fillOval(cx + 34, y - 30, 10, 10);

        // head
        g.setColor(Color.WHITE);
        g.fillOval(cx - 16, y - 34, 32, 32);
        // hollow eyes
        g.setColor(Color.BLACK);
        g.fillOval(cx - 11, y - 24, 9, 12);
        g.fillOval(cx + 2, y - 24, 9, 12);
        if (angry) {
            g.setColor(Ui.RED);
            g.fillRect(cx - 8, y - 19, 3, 3);
            g.fillRect(cx + 5, y - 19, 3, 3);
        }
        // crown
        if (!crowned) {
            if (defending) {
                shield(g, cx + 30, y + 14);
            }
            return;
        }
        g.setColor(Ui.YELLOW);
        g.fillPolygon(new int[] {cx - 16, cx - 16, cx - 9, cx, cx + 9, cx + 16, cx + 16},
                new int[] {y - 30, y - 44, y - 37, y - 48, y - 37, y - 44, y - 30}, 7);
        g.setColor(Ui.RED);
        g.fillRect(cx - 2, y - 38, 4, 4);

        if (defending) {
            shield(g, cx + 30, y + 14);
        }
    }

    /** A blue shield shown in front of a defending enemy. */
    private static void shield(Graphics2D g, int cx, int cy) {
        g.setColor(new Color(80, 150, 255));
        g.fillPolygon(new int[] {cx - 14, cx + 14, cx + 14, cx, cx - 14},
                new int[] {cy - 14, cy - 14, cy + 4, cy + 16, cy + 4}, 5);
        g.setColor(Color.WHITE);
        g.drawPolygon(new int[] {cx - 14, cx + 14, cx + 14, cx, cx - 14},
                new int[] {cy - 14, cy - 14, cy + 4, cy + 16, cy + 4}, 5);
        g.fillRect(cx - 1, cy - 10, 2, 20);
        g.fillRect(cx - 8, cy - 4, 16, 2);
    }

        // ------------------------------------------------------------------
    // Placeholder cats for party battles (swap for your own PNGs later)
    // ------------------------------------------------------------------

    /**
     * A 16x16 standing cat. Letters:
     *  k outline, f fur, e eyes, n nose, c clothes (class colour), y trim
     */
    private static final String[] CAT = {
        "...k........k...",
        "..kfk......kfk..",
        "..kffk....kffk..",
        "..kfffkkkkfffk..",
        ".kffffffffffffk.",
        ".kffeffffffeffk.",
        ".kfffffnnfffffk.",
        "..kffffffffffk..",
        "...kcccccccck...",
        "..kccccyycccck..",
        "kffkcccccccckffk",
        "...kcccccccck...",
        "...kccckkccck...",
        "...kfffkkfffk...",
        "...kkkk..kkkk...",
    };

    private static final Color[] FURS = {
        new Color(230, 150, 70), new Color(150, 150, 160), new Color(240, 220, 180),
        new Color(140, 90, 60), new Color(235, 235, 235), new Color(60, 55, 70),
    };

    /** Clothes colour per class: Catalyst, Swordscat, Tank, Healer. */
    public static Color classColor(rpg.party.CatClass cls) {
        switch (cls) {
            case CATALYST: return new Color(130, 80, 200);
            case SWORDSCAT: return new Color(200, 60, 50);
            case TANK: return new Color(110, 125, 150);
            default: return new Color(240, 170, 200);
        }
    }

    /**
     * Draw a placeholder cat. (cx, bottom) = centre of its feet.
     * Fur colour comes from the name, so each cat always looks the same.
     */
    public static void cat(Graphics2D g, String name, rpg.party.CatClass cls, int cx, int bottom, int scale) {
        Map<Character, Color> colors = new HashMap<>();
        colors.put('k', new Color(225, 225, 235)); // light outline: shows up on black
        colors.put('f', FURS[Math.abs(name.hashCode()) % FURS.length]);
        colors.put('e', new Color(30, 30, 40));
        colors.put('n', new Color(240, 130, 150));
        colors.put('c', classColor(cls));
        colors.put('y', Ui.YELLOW);
        int w = 16 * scale;
        int h = CAT.length * scale;
        sprite(g, CAT, colors, cx - w / 2, bottom - h, scale);
    }
    
        // ------------------------------------------------------------------
    // Larry, the final boss
    // ------------------------------------------------------------------

    private static final Color LARRY_FUR = new Color(22, 18, 30);
    private static final Color LARRY_FUR_LIGHT = new Color(48, 40, 62);
    private static final Color LARRY_OUTLINE = new Color(170, 160, 190);
    private static final Color LARRY_EYE = new Color(205, 215, 120);
    private static final Color LARRY_CAPE = new Color(130, 20, 40);

    /**
     * Larry: a black cat with huge sideways ears and a flat, unimpressed stare.
     * He's drawn twice: first slightly bigger in a pale colour (the outline,
     * so a black cat shows up on a black battle screen), then in black on top.
     * (cx, cy) = the middle of his face.
     */
    public static void larry(Graphics2D g, int cx, int cy, int t, boolean angry) {
        int y = cy + (int) Math.round(Math.sin(t * 0.05) * 2);

        // your Larry sprite, if it's in assets/sprites (3x size)
        if (Sprites.draw(g, "Larry", cx, y + 66, 3, false)) {
            return;
        }

        // outline pass, then fur pass
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    larrySilhouette(g, cx + dx, y + dy, LARRY_OUTLINE);
                }
            }
        }
        larrySilhouette(g, cx, y, LARRY_FUR);

        // royal cape over the shoulders + gold chain of office
        g.setColor(LARRY_CAPE);
        g.fillPolygon(new int[] {cx - 34, cx + 34, cx + 26, cx - 26},
                new int[] {y + 68, y + 68, y + 26, y + 26}, 4);
        g.setColor(LARRY_FUR);
        g.fillPolygon(new int[] {cx - 12, cx + 12, cx}, new int[] {y + 26, y + 26, y + 50}, 3);
        g.setColor(Ui.YELLOW);
        g.drawArc(cx - 14, y + 14, 28, 22, 200, 140);
        g.fillOval(cx - 4, y + 32, 8, 8);

        // inner ears
        g.setColor(LARRY_FUR_LIGHT);
        g.fillPolygon(new int[] {cx - 24, cx - 36, cx - 14}, new int[] {y - 10, y - 36, y - 18}, 3);
        g.fillPolygon(new int[] {cx + 24, cx + 36, cx + 14}, new int[] {y - 10, y - 36, y - 18}, 3);

        // eyes: pale yellow-green with thin slit pupils
        g.setColor(LARRY_EYE);
        g.fillOval(cx - 15, y - 7, 11, 9);
        g.fillOval(cx + 4, y - 7, 11, 9);
        g.setColor(Color.BLACK);
        g.fillRect(cx - 10, y - 6, 2, 7);
        g.fillRect(cx + 9, y - 6, 2, 7);
        g.setColor(Color.WHITE);
        g.fillRect(cx - 13, y - 5, 1, 1);
        g.fillRect(cx + 6, y - 5, 1, 1);
        // heavy, unimpressed eyelids
        g.setColor(LARRY_FUR);
        g.fillRect(cx - 16, y - 8, 13, 3);
        g.fillRect(cx + 3, y - 8, 13, 3);
        if (angry) {
            g.setColor(Ui.RED);
            g.drawLine(cx - 16, y - 10, cx - 5, y - 7);
            g.drawLine(cx + 15, y - 10, cx + 4, y - 7);
        }

        // nose + slightly open mouth
        g.setColor(LARRY_FUR_LIGHT);
        g.fillPolygon(new int[] {cx - 3, cx + 3, cx}, new int[] {y + 4, y + 4, y + 7}, 3);
        g.setColor(new Color(90, 50, 70));
        g.fillOval(cx - 3, y + 9, 6, 4);

        // whiskers
        g.setColor(new Color(120, 115, 135));
        g.drawLine(cx - 8, y + 7, cx - 26, y + 4);
        g.drawLine(cx - 8, y + 9, cx - 26, y + 11);
        g.drawLine(cx + 8, y + 7, cx + 26, y + 4);
        g.drawLine(cx + 8, y + 9, cx + 26, y + 11);

        // small tilted crown between the ears
        g.setColor(Ui.YELLOW);
        g.fillPolygon(new int[] {cx - 9, cx - 9, cx - 5, cx, cx + 5, cx + 9, cx + 9},
                new int[] {y - 18, y - 26, y - 22, y - 28, y - 22, y - 26, y - 18}, 7);
        g.setColor(Ui.RED);
        g.fillRect(cx - 1, y - 23, 2, 2);
    }

    /** Larry's shape in one colour: ears, head, neck and body. */
    private static void larrySilhouette(Graphics2D g, int cx, int y, Color c) {
        g.setColor(c);
        // big ears sticking out sideways, like his photo
        g.fillPolygon(new int[] {cx - 20, cx - 40, cx - 8}, new int[] {y - 6, y - 40, y - 20}, 3);
        g.fillPolygon(new int[] {cx + 20, cx + 40, cx + 8}, new int[] {y - 6, y - 40, y - 20}, 3);
        // head: wide at the cheeks, narrower at the chin
        g.fillOval(cx - 24, y - 22, 48, 38);
        g.fillOval(cx - 15, y - 2, 30, 20);
        // neck + body
        g.fillRect(cx - 10, y + 12, 20, 16);
        g.fillOval(cx - 26, y + 22, 52, 50);
    }

    // ------------------------------------------------------------------
    // Scenery
    // ------------------------------------------------------------------

    public static void tree(Graphics2D g, int x, int y) {
        g.setColor(new Color(90, 58, 34));
        g.fillRect(x + 6, y + 14, 4, 6);
        g.setColor(new Color(30, 100, 50));
        g.fillOval(x, y, 16, 16);
        g.setColor(new Color(50, 140, 70));
        g.fillOval(x + 3, y + 2, 9, 8);
    }

    public static void darkTree(Graphics2D g, int x, int y, int size) {
        g.setColor(new Color(20, 40, 30));
        g.fillPolygon(new int[] {x, x + size / 2, x + size}, new int[] {y + size * 2, y, y + size * 2}, 3);
        g.fillRect(x + size / 2 - 2, y + size * 2, 4, size / 2);
    }

    /** A building with a roof, a door and two windows. */
    public static void building(Graphics2D g, int x, int y, int w, int h, Color wall, Color roof, String sign) {
        int roofH = h / 3;
        // walls
        g.setColor(wall);
        g.fillRect(x, y + roofH, w, h - roofH);
        g.setColor(wall.darker());
        for (int yy = y + roofH + 6; yy < y + h; yy += 6) {
            g.drawLine(x, yy, x + w - 1, yy);
        }
        // roof
        g.setColor(roof);
        g.fillPolygon(new int[] {x - 4, x + w + 4, x + w - 8, x + 8},
                new int[] {y + roofH, y + roofH, y, y}, 4);
        g.setColor(roof.darker());
        g.drawLine(x - 4, y + roofH, x + w + 3, y + roofH);
        // door
        int dx = x + w / 2 - 8;
        g.setColor(new Color(70, 40, 20));
        g.fillRect(dx, y + h - 16, 16, 16);
        g.setColor(new Color(220, 180, 60));
        g.fillRect(dx + 11, y + h - 9, 2, 2);
        // windows
        g.setColor(new Color(255, 230, 140));
        g.fillRect(x + 6, y + roofH + 6, 10, 8);
        g.fillRect(x + w - 16, y + roofH + 6, 10, 8);
        g.setColor(new Color(70, 40, 20));
        g.drawRect(x + 6, y + roofH + 6, 10, 8);
        g.drawRect(x + w - 16, y + roofH + 6, 10, 8);
        // sign
        if (sign != null) {
            int sw = Ui.width(g, sign, Ui.SMALL) + 6;
            int sx = x + w / 2 - sw / 2;
            int sy = y + roofH + 2;
            g.setColor(new Color(110, 70, 35));
            g.fillRect(sx, sy, sw, 10);
            Ui.text(g, sign, sx + 3, sy + 1, Ui.SMALL, Color.WHITE);
        }
    }
}
