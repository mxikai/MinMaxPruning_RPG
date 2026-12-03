package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;

import rpg.ui.Art;

/** Shared room backgrounds for the dialogue screens. */
final class Backgrounds {

    private Backgrounds() {
    }

    /** Wooden interior with a floor. */
    static void woodenRoom(Graphics2D g, Color wall) {
        g.setColor(wall);
        g.fillRect(0, 13, 320, 147);
        g.setColor(wall.darker());
        for (int x = 0; x < 320; x += 20) {
            g.drawLine(x, 13, x, 110);
        }
        g.setColor(new Color(110, 70, 40));
        g.fillRect(0, 110, 320, 50);
        g.setColor(new Color(90, 55, 30));
        for (int y = 116; y < 160; y += 8) {
            g.drawLine(0, y, 320, y);
        }
    }

    /** The innkeeper's bedroom for the opening scene. */
    static void bedroom(Graphics2D g, int ticks) {
        woodenRoom(g, new Color(150, 110, 75));
        // window with morning sun
        g.setColor(new Color(255, 230, 150));
        g.fillRect(200, 30, 50, 40);
        g.setColor(new Color(90, 55, 30));
        g.drawRect(200, 30, 50, 40);
        g.drawLine(225, 30, 225, 70);
        g.drawLine(200, 50, 250, 50);
        // bed
        g.setColor(new Color(90, 55, 30));
        g.fillRect(20, 92, 110, 30);
        g.setColor(new Color(240, 240, 240));
        g.fillRect(24, 86, 26, 12);
        g.setColor(new Color(60, 110, 180));
        g.fillRect(48, 88, 80, 22);
    }

    /** Town street seen from outside (used by the woods scene). */
    static void outdoors(Graphics2D g, Color sky) {
        g.setColor(sky);
        g.fillRect(0, 13, 320, 90);
        g.setColor(new Color(90, 170, 72));
        g.fillRect(0, 100, 320, 60);
        g.setColor(new Color(74, 140, 60));
        for (int i = 0; i < 40; i++) {
            g.fillRect((i * 37) % 320, 104 + (i * 13) % 50, 2, 2);
        }
    }

    static void forest(Graphics2D g) {
        g.setColor(new Color(10, 22, 18));
        g.fillRect(0, 13, 320, 147);
        for (int i = 0; i < 12; i++) {
            Art.darkTree(g, i * 28 - 6, 20 + (i % 3) * 10, 22 + (i % 2) * 8);
        }
        g.setColor(new Color(25, 50, 35));
        g.fillRect(0, 120, 320, 40);
    }
}
