package rpg.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import rpg.GameData;

/**
 * Drawing helpers: boxes, text, bars, the heart cursor, the HUD.
 *
 * TEXT IS DRAWN DIFFERENTLY FROM EVERYTHING ELSE. The pixel art is drawn on
 * the small 320x240 screen and blown up 3x, which made the old font chunky
 * and hard to read. Text is instead queued up here and drawn by Game AFTER
 * the scale-up, at full resolution, with a real pixel font (Pixelify Sans).
 * Coordinates are still in 320x240 "game units", so layouts don't change.
 */
public final class Ui {

    /** Put the font file here (see README). Falls back to Monospaced if missing. */
    private static final String FONT_FILE = "assets/fonts/PixelifySans-Regular.ttf";
    private static final Font BASE = loadBaseFont();

    public static final Font FONT = BASE.deriveFont(9.5f);
    public static final Font SMALL = BASE.deriveFont(7.5f);
    public static final Font BIG = BASE.deriveFont(20f);

    /** How text is measured: the same 3x scale it will be drawn at. */
    private static final FontRenderContext FRC =
            new FontRenderContext(AffineTransform.getScaleInstance(3, 3), false, true);

    private static Font loadBaseFont() {
        try {
            return Font.createFont(Font.TRUETYPE_FONT, new File(FONT_FILE));
        } catch (Exception e) {
            System.out.println("[Ui] Couldn't load " + FONT_FILE + ", using Monospaced instead.");
            return new Font(Font.MONOSPACED, Font.BOLD, 10);
        }
    }

    // ---- the text queue -------------------------------------------------

    private static final class TextCmd {
        final String s;
        final float x;
        final float y;
        final Font font;
        final Color color;

        TextCmd(String s, float x, float y, Font font, Color color) {
            this.s = s;
            this.x = x;
            this.y = y;
            this.font = font;
            this.color = color;
        }
    }

    private static final List<TextCmd> QUEUE = new ArrayList<>();

    /** Called by Game at the start of every frame. */
    public static void beginFrame() {
        QUEUE.clear();
    }

    /** Called by Game after the pixel art is scaled up: draws all queued text crisply. */
    public static void flushText(Graphics2D g, double scale) {
        AffineTransform old = g.getTransform();
        g.scale(scale, scale);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        for (TextCmd t : QUEUE) {
            g.setFont(t.font);
            g.setColor(t.color);
            g.drawString(t.s, t.x, t.y);
        }
        g.setTransform(old);
    }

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
        if (s.isEmpty()) {
            return;
        }
        float ascent = font.getLineMetrics(s, FRC).getAscent();
        QUEUE.add(new TextCmd(s, x, y + ascent - 1, font, color));
    }

    public static void text(Graphics2D g, String s, int x, int y) {
        text(g, s, x, y, FONT, Color.WHITE);
    }

    public static void centered(Graphics2D g, String s, int cx, int y, Font font, Color color) {
        text(g, s, cx - width(g, s, font) / 2, y, font, color);
    }

    /** Width of a string in game units (the 320x240 coordinates). */
    public static int width(Graphics2D g, String s, Font font) {
        return (int) Math.ceil(font.getStringBounds(s, FRC).getWidth());
    }

    /** Word-wrap text to a width in game units. Supports \n for forced breaks. */
    public static List<String> wrap(Font font, String text, int width) {
        List<String> lines = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String tryLine = line.length() == 0 ? word : line + " " + word;
                if (width(null, tryLine, font) > width && line.length() > 0) {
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
        List<String> lines = wrap(FONT, tw.fullText(), width);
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
        int lh = (int) Math.ceil(font.getLineMetrics(s, FRC).getHeight());
        int row = 0;
        for (String line : wrap(font, s, width)) {
            text(g, line, x, y + row * lh, font, color);
            row++;
        }
    }

    /** A bar like an HP bar: background colour, then the filled part. */
    public static void bar(Graphics2D g, int x, int y, int w, int h, int value, int max, Color fill, Color back) {
        g.setColor(back);
        g.fillRect(x, y, w, h);
        int fw = (int) ((float) value / max * w);
        g.setColor(fill);
        g.fillRect(x, y, fw, h);
    }
}