package rpg.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Loads your PNG sprites from assets/sprites/ once, at startup.
 *
 * A file is found by the cat's NAME, so "02_Banana_Cat.png" is the sprite
 * for "Banana Cat" and "npc1_Larry.png" is the sprite for "Larry". The
 * number/npc prefix and the underscores are ignored, and so are capitals.
 *
 * If a sprite is missing, draw() returns false and the caller draws a
 * placeholder instead, so you can add art one cat at a time.
 */
public final class Sprites {

    private static final String DIR = "assets/sprites";
    private static final Map<String, BufferedImage> BY_NAME = load();

    private Sprites() {
    }

    /**
     * "02_Banana_Cat" -> "bananacat", "npc1_Larry" -> "larry",
     * "boss1_Warden_Barnacle" -> "wardenbarnacle", "Banana Cat" -> "bananacat".
     * (Any prefix like 00_, npc1_, boss1_, guard1_ is ignored.)
     */
    static String key(String name) {
        String s = name.toLowerCase();
        s = s.replaceFirst("^[a-z]*\\d+_", "");
        return s.replaceAll("[^a-z]", "");
    }

    private static Map<String, BufferedImage> load() {
        Map<String, BufferedImage> map = new HashMap<>();
        File[] files = new File(DIR).listFiles((d, n) -> n.toLowerCase().endsWith(".png"));
        if (files == null) {
            System.out.println("[Sprites] No " + DIR + " folder found, using placeholders.");
            return map;
        }
        for (File f : files) {
            try {
                BufferedImage img = ImageIO.read(f);
                String base = f.getName().substring(0, f.getName().length() - 4);
                map.put(key(base), img);
            } catch (Exception e) {
                System.out.println("[Sprites] Couldn't read " + f.getName());
            }
        }
        System.out.println("[Sprites] Loaded " + map.size() + " sprites.");
        return map;
    }

    public static BufferedImage get(String name) {
        return BY_NAME.get(key(name));
    }

    /**
     * Draw a sprite with its feet at (cx, bottom). flip = face left.
     * Returns false (and draws nothing) if there's no sprite for this name.
     */
    public static boolean draw(Graphics2D g, String name, int cx, int bottom, int scale, boolean flip) {
        BufferedImage img = get(name);
        if (img == null) {
            return false;
        }
        int w = img.getWidth() * scale;
        int h = img.getHeight() * scale;
        int x = cx - w / 2;
        int y = bottom - h;
        if (flip) {
            g.drawImage(img, x + w, y, -w, h, null);
        } else {
            g.drawImage(img, x, y, w, h, null);
        }
        return true;
    }
}
