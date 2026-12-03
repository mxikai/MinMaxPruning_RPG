package rpg.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

import rpg.GameData;

/** Drawing helpers: boxes, text, bars, the heart cursor, the HUD. */
public final class Ui {

    public static final Font FONT = new Font(Font.MONOSPACED, Font.BOLD, 10);
    public static final Font SMALL = new Font(Font.MONOSPACED, Font.PLAIN, 8);
    public static final Font BIG = new Font(Font.MONOSPACED, Font.BOLD, 22);

    public static final Color ORANGE = new Color(255, 128, 0);
    public static final Color YELLOW = new Color(255, 230, 40);
    public static final Color RED = new Color(220, 30, 40);
    public static final Color GREEN = new Color(60, 200, 80);
    public static final Color GREY = new Color(140, 140, 140);
    public static final Color DARK = new Color(20, 20, 28);

    public static final int LINE = 12;

    private Ui() {
    }

    /** Black box with a 2px white border. */
    public static void box(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(Color.BLACK);
        g.fillRect(x, y, w, h);
        g.setColor(Color.WHITE);
        g.drawRect(x, y, w - 1, h - 1);
        g.drawRect(x + 1, y + 1, w - 3, h - 3);
    }

    /** Draw text with (x, y) as its TOP-left corner. */
    public static void text(Graphics2D g, String s, int x, int y, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        g.drawString(s, x, y + g.getFontMetrics().getAscent() - 1);
    }

    public static void text(Graphics2D g, String s, int x, int y) {
        text(g, s, x, y, FONT, Color.WHITE);
    }

    public static void centered(Graphics2D g, String s, int cx, int y, Font font, Color color) {
        g.setFont(font);
        int w = g.getFontMetrics().stringWidth(s);
        text(g, s, cx - w / 2, y, font, color);
    }

    public static int width(Graphics2D g, String s, Font font) {
        return g.getFontMetrics(font).stringWidth(s);
    }

    /** Word-wrap text to a pixel width. Supports \n for forced breaks. */
    public static List<String> wrap(FontMetrics fm, String text, int width) {
        List<String> lines = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String tryLine = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(tryLine) > width && line.length() > 0) {
                    lines.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(tryLine);
                }
            }
            lines.add(line.toString());
        }
        return lines;
    }

    /**
     * Draw typewriter text. We wrap the FULL text first and then only show
     * the first N letters, so words don't jump between lines while typing.
     */
    public static void typed(Graphics2D g, Typewriter tw, int x, int y, int width, Color color) {
        g.setFont(FONT);
        List<String> lines = wrap(g.getFontMetrics(), tw.fullText(), width);
        int left = tw.shownCount();
        int row = 0;
        for (String line : lines) {
            if (left <= 0) {
                break;
            }
            String part = line.length() <= left ? line : line.substring(0, left);
            text(g, part, x, y + row * LINE, FONT, color);
            left -= line.length() + 1; // +1 for the space/newline that was eaten
            row++;
        }
    }

    public static void paragraph(Graphics2D g, String s, int x, int y, int width, Font font, Color color) {
        g.setFont(font);
        int lh = g.getFontMetrics().getHeight();
        int row = 0;
        for (String line : wrap(g.getFontMetrics(), s, width)) {
            text(g, line, x, y + row * lh, font, color);
            row++;
        }
    }

    /** A bar like an HP bar: background colour, then the filled part. */
    public static void bar(Graphics2D g, int x, int y, int w, int h, int value, int max, Color fill, Color back) {
        g.setColor(back);
        g.fillRect(x, y, w, h);
        int fw = max <= 0 ? 0 : Math.max(0, Math.min(w, w * value / max));
        g.setColor(fill);
        g.fillRect(x, y, fw, h);
    }

    private static final String[] HEART = {
        ".rr.rr.",
        "rrrrrrr",
        "rrrrrrr",
        ".rrrrr.",
        "..rrr..",
        "...r...",
    };

    /** The little red heart used as a menu cursor. */
    public static void heart(Graphics2D g, int x, int y) {
        g.setColor(RED);
        for (int r = 0; r < HEART.length; r++) {
            for (int c = 0; c < HEART[r].length(); c++) {
                if (HEART[r].charAt(c) == 'r') {
                    g.fillRect(x + c, y + r, 1, 1);
                }
            }
        }
    }

    /** Stats strip along the top of the screen. */
    public static void hud(Graphics2D g, GameData d) {
        g.setColor(new Color(0, 0, 0, 200));
        g.fillRect(0, 0, 320, 13);
        int x = 4;
        text(g, d.name.toUpperCase(), x, 2, SMALL, Color.WHITE);
        x += 58;
        text(g, "HP", x, 2, SMALL, Color.WHITE);
        bar(g, x + 12, 4, 36, 6, d.hp, GameData.MAX_HP, YELLOW, RED);
        text(g, d.hp + "", x + 52, 2, SMALL, Color.WHITE);
        x += 72;
        text(g, "ST", x, 2, SMALL, Color.WHITE);
        bar(g, x + 12, 4, 30, 6, d.stamina, GameData.MAX_STAMINA, GREEN, DARK);
        text(g, d.stamina + "", x + 46, 2, SMALL, Color.WHITE);
        x += 66;
        text(g, d.gold + "G", x, 2, SMALL, YELLOW);
        x += 34;
        text(g, d.weapon.label, x, 2, SMALL, Color.WHITE);
        if (d.hasCrown) {
            text(g, "*", 312, 2, SMALL, YELLOW);
        }
    }

    /** Draws an options list with the heart next to the selected one. */
    public static void options(Graphics2D g, String[] opts, int selected, int x, int y) {
        for (int i = 0; i < opts.length; i++) {
            Color c = i == selected ? YELLOW : Color.WHITE;
            text(g, opts[i], x + 12, y + i * 14, FONT, c);
            if (i == selected) {
                heart(g, x + 1, y + i * 14 + 2);
            }
        }
    }
}
