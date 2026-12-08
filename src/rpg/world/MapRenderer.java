package rpg.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Draws a whole GameMap once into one big image (tiles + buildings), so
 * walking around only has to copy part of it each frame.
 *
 * Everything here is drawn with code in a GBA-style palette that matches
 * the world map (purrmap.py). To use your own tile art later, replace the
 * drawTile(...) cases with image draws.
 */
public final class MapRenderer {

    private static final int T = GameMap.TILE;
    private static final Color OUTLINE = new Color(36, 28, 44);

    private final GameMap map;
    private final Color grass;
    private final Color grassLight;
    private final Color grassDark;

    private MapRenderer(GameMap map) {
        this.map = map;
        switch (map.ground) {
            case "scrub":
                grass = new Color(172, 176, 100);
                grassLight = new Color(198, 196, 122);
                grassDark = new Color(138, 140, 80);
                break;
            case "sand":
                grass = new Color(150, 196, 104);
                grassLight = new Color(184, 220, 128);
                grassDark = new Color(112, 160, 80);
                break;
            case "cave":
                grass = new Color(120, 104, 96);
                grassLight = new Color(146, 128, 116);
                grassDark = new Color(92, 80, 76);
                break;
            default:
                grass = new Color(112, 200, 88);
                grassLight = new Color(156, 226, 112);
                grassDark = new Color(72, 160, 72);
        }
    }

    public static BufferedImage render(GameMap map) {
        return new MapRenderer(map).draw();
    }

    private BufferedImage draw() {
        BufferedImage img = new BufferedImage(map.width * T, map.height * T, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        // ground first, then things that stick up (trees, buildings) row by row
        for (int y = 0; y < map.height; y++) {
            for (int x = 0; x < map.width; x++) {
                drawGround(g, x, y);
            }
        }
        for (int y = 0; y < map.height; y++) {
            for (int x = 0; x < map.width; x++) {
                drawTall(g, x, y);
            }
        }
        for (GameMap.Building b : map.buildings) {
            drawBuilding(g, b);
        }
        g.dispose();
        return img;
    }

    /** Cheap repeatable "random" number per tile, so maps look the same every time. */
    private static int hash(int x, int y, int salt) {
        int h = x * 73856093 ^ y * 19349663 ^ salt * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    private char groundOf(int x, int y) {
        char c = map.at(x, y);
        if (map.isExit(x, y)) {
            // an exit looks like whatever path is next to it
            for (int[] d : new int[][] {{0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
                char n = map.at(x + d[0], y + d[1]);
                if ("=:-_bc".indexOf(n) >= 0) {
                    return n == 'b' ? '=' : n;
                }
            }
            return '.';
        }
        if ("ISBGHKTPDrf,\"FYh".indexOf(c) >= 0) {
            return '.';
        }
        if (c == '#' || c == 'o') {
            return '_';
        }
        return c;
    }

    private void drawGround(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        char c = groundOf(x, y);
        char real = map.at(x, y);
        switch (c) {
            case '=': drawPath(g, x, y, new Color(214, 182, 126), new Color(176, 140, 92), '='); break;
            case ':': drawPath(g, x, y, new Color(236, 214, 150), new Color(212, 184, 122), ':'); break;
            case '-': drawCobble(g, px, py); break;
            case '~': drawWater(g, x, y); break;
            case 'b': drawBridge(g, x, y); break;
            case '_': drawPath(g, x, y, new Color(132, 116, 104), new Color(104, 90, 82), '_'); break;
            case '^': drawCliff(g, x, y); break;
            case 'c': drawCarpet(g, x, y); break;
            case 'w': drawCobble(g, px, py); break;
            default: drawGrass(g, px, py, x, y);
        }
        if (real == ',') {
            Color[] f = {new Color(240, 80, 96), new Color(255, 220, 80), new Color(250, 160, 200), Color.WHITE};
            for (int k = 0; k < 4; k++) {
                int h = hash(x, y, k);
                g.setColor(f[h % f.length]);
                g.fillRect(px + 2 + h % 11, py + 2 + (h / 11) % 11, 2, 2);
            }
        }
        if (real == '"') {
            drawTallGrass(g, px, py);
        }
        if (real == 'h') {
            drawWheat(g, px, py);
        }
    }

    /** Red royal carpet with gold edges. */
    private void drawCarpet(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        g.setColor(new Color(176, 36, 52));
        g.fillRect(px, py, T, T);
        g.setColor(new Color(150, 26, 42));
        g.fillRect(px + (x % 2) * 8, py + (y % 2) * 8, 8, 8);
        g.setColor(new Color(236, 188, 64));
        if (map.at(x - 1, y) != 'c') {
            g.fillRect(px, py, 2, T);
        }
        if (map.at(x + 1, y) != 'c') {
            g.fillRect(px + T - 2, py, 2, T);
        }
    }

    /** Golden wheat: walkable, and wild cats hide in it like tall grass. */
    private void drawWheat(Graphics2D g, int px, int py) {
        g.setColor(new Color(214, 170, 64));
        g.fillRect(px, py, T, T);
        for (int i = 0; i < 4; i++) {
            int sx = px + 1 + i * 4;
            g.setColor(new Color(170, 124, 40));
            g.fillRect(sx + 1, py + 6, 1, 10);
            g.setColor(new Color(246, 214, 108));
            g.fillRect(sx, py + 2 + (i % 2) * 2, 3, 5);
            g.setColor(new Color(190, 140, 44));
            g.fillRect(sx + 1, py + 3 + (i % 2) * 2, 1, 3);
        }
    }

    private void drawGrass(Graphics2D g, int px, int py, int x, int y) {
        g.setColor(grass);
        g.fillRect(px, py, T, T);
        for (int k = 0; k < 3; k++) {
            int h = hash(x, y, k + 7);
            g.setColor(k == 0 ? grassDark : grassLight);
            int sx = px + h % 14;
            int sy = py + (h / 14) % 14;
            g.fillRect(sx, sy, 1, 2);
            g.fillRect(sx + 2, sy + 1, 1, 1);
        }
    }

    private void drawTallGrass(Graphics2D g, int px, int py) {
        Color mid = new Color(58, 142, 66);
        Color dark = new Color(36, 100, 50);
        Color light = new Color(124, 204, 100);
        for (int j = 0; j < T; j++) {
            for (int i = 0; i < T; i++) {
                Color c = mid;
                if (j % 4 == 3) {
                    c = dark;
                } else if (j % 4 == 0 && (i + (j / 4) * 2) % 4 == 1) {
                    c = light;
                }
                g.setColor(c);
                g.fillRect(px + i, py + j, 1, 1);
            }
        }
        // little V-shaped blades
        g.setColor(light);
        for (int k = 0; k < 4; k++) {
            int bx = px + 2 + (k % 2) * 8;
            int by = py + 2 + (k / 2) * 8;
            g.fillRect(bx, by + 1, 1, 2);
            g.fillRect(bx + 2, by, 1, 3);
            g.fillRect(bx + 4, by + 1, 1, 2);
        }
    }

    /** A path/sand/cave floor with a darker rim where it meets something else. */
    private void drawPath(Graphics2D g, int x, int y, Color base, Color rim, char kind) {
        int px = x * T;
        int py = y * T;
        g.setColor(base);
        g.fillRect(px, py, T, T);
        for (int k = 0; k < 3; k++) {
            int h = hash(x, y, k + 3);
            g.setColor(rim);
            g.fillRect(px + h % 15, py + (h / 15) % 15, 1, 1);
        }
        g.setColor(rim);
        if (groundOf(x, y - 1) != kind && map.at(x, y - 1) != 'b') {
            g.fillRect(px, py, T, 1);
        }
        if (groundOf(x, y + 1) != kind && map.at(x, y + 1) != 'b') {
            g.fillRect(px, py + T - 1, T, 1);
        }
        if (groundOf(x - 1, y) != kind && map.at(x - 1, y) != 'b') {
            g.fillRect(px, py, 1, T);
        }
        if (groundOf(x + 1, y) != kind && map.at(x + 1, y) != 'b') {
            g.fillRect(px + T - 1, py, 1, T);
        }
    }

    private void drawCobble(Graphics2D g, int px, int py) {
        g.setColor(new Color(200, 196, 186));
        g.fillRect(px, py, T, T);
        g.setColor(new Color(166, 160, 150));
        for (int j = 0; j < T; j += 4) {
            g.fillRect(px, py + j, T, 1);
            int off = (j / 4) % 2 == 0 ? 0 : 4;
            for (int i = off; i < T; i += 8) {
                g.fillRect(px + i, py + j, 1, 4);
            }
        }
    }

    private void drawWater(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        g.setColor(new Color(64, 136, 224));
        g.fillRect(px, py, T, T);
        g.setColor(new Color(176, 220, 248));
        int h = hash(x, y, 1);
        int wx = px + 2 + h % 8;
        int wy = py + 3 + (h / 8) % 9;
        g.fillRect(wx, wy, 1, 1);
        g.fillRect(wx + 1, wy - 1, 2, 1);
        g.fillRect(wx + 3, wy, 1, 1);
        // light shore line where water meets land
        g.setColor(new Color(104, 180, 236));
        if (map.at(x, y - 1) != '~' && map.at(x, y - 1) != 'b') {
            g.fillRect(px, py, T, 2);
        }
        if (map.at(x - 1, y) != '~' && map.at(x - 1, y) != 'b') {
            g.fillRect(px, py, 2, T);
        }
        if (map.at(x + 1, y) != '~' && map.at(x + 1, y) != 'b') {
            g.fillRect(px + T - 2, py, 2, T);
        }
    }

    private void drawBridge(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        drawWater(g, x, y);
        boolean vertical = map.at(x, y - 1) == 'b' || map.at(x, y + 1) == 'b';
        for (int k = 0; k < T; k++) {
            boolean dark = k % 4 == 3;
            g.setColor(dark ? new Color(132, 88, 52) : new Color(176, 124, 76));
            if (vertical) {
                g.fillRect(px + 1, py + k, T - 2, 1);
            } else {
                g.fillRect(px + k, py + 1, 1, T - 2);
            }
        }
        g.setColor(OUTLINE);
        if (vertical) {
            g.fillRect(px, py, 1, T);
            g.fillRect(px + T - 1, py, 1, T);
        } else {
            g.fillRect(px, py, T, 1);
            g.fillRect(px, py + T - 1, T, 1);
        }
    }

    private void drawCliff(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        g.setColor(new Color(160, 128, 96));
        g.fillRect(px, py, T, T);
        g.setColor(new Color(128, 98, 74));
        for (int j = 3; j < T; j += 5) {
            g.fillRect(px, py + j, T, 2);
        }
        g.setColor(new Color(196, 166, 126));
        if (map.at(x, y - 1) != '^') {
            g.fillRect(px, py, T, 3);
        }
        g.setColor(OUTLINE);
        if (map.at(x, y + 1) != '^') {
            g.fillRect(px, py + T - 1, T, 1);
        }
    }

    // ------------------------------------------------------------------
    // Things that stick up
    // ------------------------------------------------------------------

    private void drawTall(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        switch (map.at(x, y)) {
            case 'T': drawTree(g, px, py, x, y); break;
            case 'P': drawPalm(g, px, py); break;
            case 'D': drawDeadTree(g, px, py); break;
            case 'r': drawRock(g, px, py); break;
            case 'f': drawFence(g, x, y); break;
            case '#': drawCaveWall(g, x, y); break;
            case 'o': drawCaveMouth(g, px, py); break;
            case 'w': drawCastleWall(g, x, y); break;
            case 'F': drawFountain(g, px, py); break;
            case 'Y': drawStatue(g, px, py); break;
            default:
        }
    }

    /** Grey palace bricks with a gold trim on top. */
    private void drawCastleWall(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        g.setColor(new Color(150, 150, 170));
        g.fillRect(px, py, T, T);
        g.setColor(new Color(118, 118, 140));
        for (int row = 0; row < 4; row++) {
            g.fillRect(px, py + row * 4 + 3, T, 1);
            int off = (row % 2) * 4;
            g.fillRect(px + off, py + row * 4, 1, 3);
            g.fillRect(px + off + 8, py + row * 4, 1, 3);
        }
        if (map.at(x, y - 1) != 'w') {
            g.setColor(new Color(236, 188, 64));
            g.fillRect(px, py, T, 2);
        }
        if (map.at(x, y + 1) != 'w') {
            g.setColor(OUTLINE);
            g.fillRect(px, py + T - 1, T, 1);
        }
    }

    private void drawFountain(Graphics2D g, int px, int py) {
        g.setColor(OUTLINE);
        g.fillOval(px, py + 2, 16, 13);
        g.setColor(new Color(220, 220, 230));
        g.fillOval(px + 1, py + 3, 14, 11);
        g.setColor(new Color(90, 170, 240));
        g.fillOval(px + 3, py + 5, 10, 7);
        g.setColor(new Color(220, 220, 230));
        g.fillRect(px + 7, py - 2, 2, 9);
        g.setColor(new Color(200, 236, 255));
        g.fillRect(px + 5, py - 3, 6, 2);
        g.fillRect(px + 4, py, 1, 3);
        g.fillRect(px + 11, py, 1, 3);
    }

    /** A black cat statue on a gold pedestal (it's Larry, of course). */
    private void drawStatue(Graphics2D g, int px, int py) {
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRect(px + 2, py + 14, 14, 2);
        g.setColor(new Color(196, 150, 48));
        g.fillRect(px + 2, py + 11, 12, 4);
        g.setColor(new Color(236, 188, 64));
        g.fillRect(px + 3, py + 11, 10, 1);
        g.setColor(new Color(28, 26, 34));
        g.fillOval(px + 4, py + 4, 8, 8);
        g.fillRect(px + 3, py - 4, 10, 8);
        g.fillPolygon(new int[] {px + 1, px + 5, px + 6}, new int[] {py - 8, py - 3, py - 1}, 3);
        g.fillPolygon(new int[] {px + 15, px + 11, px + 10}, new int[] {py - 8, py - 3, py - 1}, 3);
        g.setColor(new Color(236, 214, 90));
        g.fillRect(px + 5, py - 1, 2, 1);
        g.fillRect(px + 9, py - 1, 2, 1);
    }

    private void drawTree(Graphics2D g, int px, int py, int x, int y) {
        boolean north = !map.ground.equals("scrub");
        Color dark = north ? new Color(46, 126, 56) : new Color(98, 110, 58);
        Color mid = north ? new Color(80, 176, 72) : new Color(132, 148, 74);
        Color light = north ? new Color(156, 226, 108) : new Color(178, 186, 106);
        g.setColor(new Color(92, 62, 42));
        g.fillRect(px + 6, py + 11, 4, 5);
        g.setColor(OUTLINE);
        g.fillOval(px, py - 2, 16, 15);
        g.setColor(dark);
        g.fillOval(px + 1, py - 1, 14, 13);
        g.setColor(mid);
        g.fillOval(px + 2, py - 1, 11, 10);
        g.setColor(light);
        g.fillOval(px + 4, py, 5, 4);
        if (hash(x, y, 9) % 5 == 0) { // the odd yarn-ball tree
            g.setColor(new Color(234, 130, 172));
            g.fillOval(px + 9, py + 5, 4, 4);
        }
    }

    private void drawPalm(Graphics2D g, int px, int py) {
        g.setColor(new Color(186, 146, 96));
        g.fillRect(px + 7, py + 4, 2, 12);
        g.setColor(new Color(72, 172, 72));
        g.fillRect(px + 1, py + 2, 14, 2);
        g.fillRect(px, py + 3, 3, 3);
        g.fillRect(px + 13, py + 3, 3, 3);
        g.fillRect(px + 4, py, 8, 2);
        g.setColor(new Color(150, 100, 60));
        g.fillRect(px + 6, py + 4, 2, 2);
    }

    private void drawDeadTree(Graphics2D g, int px, int py) {
        g.setColor(new Color(118, 92, 70));
        g.fillRect(px + 7, py + 4, 2, 12);
        g.fillRect(px + 3, py + 3, 1, 4);
        g.fillRect(px + 4, py + 6, 3, 1);
        g.fillRect(px + 12, py + 2, 1, 5);
        g.fillRect(px + 9, py + 6, 3, 1);
    }

    private void drawRock(Graphics2D g, int px, int py) {
        g.setColor(OUTLINE);
        g.fillOval(px + 1, py + 3, 14, 12);
        g.setColor(new Color(150, 134, 116));
        g.fillOval(px + 2, py + 4, 12, 10);
        g.setColor(new Color(196, 182, 160));
        g.fillOval(px + 4, py + 5, 5, 3);
    }

    private void drawFence(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        g.setColor(new Color(150, 102, 62));
        g.fillRect(px, py + 6, T, 2);
        g.fillRect(px, py + 11, T, 2);
        g.setColor(new Color(110, 74, 46));
        g.fillRect(px + 2, py + 3, 3, 12);
        g.fillRect(px + 11, py + 3, 3, 12);
    }

    private void drawCaveWall(Graphics2D g, int x, int y) {
        int px = x * T;
        int py = y * T;
        g.setColor(new Color(70, 58, 56));
        g.fillRect(px, py, T, T);
        g.setColor(new Color(98, 84, 78));
        int h = hash(x, y, 4);
        g.fillRect(px + h % 10, py + 2 + (h / 10) % 6, 5, 3);
        g.setColor(new Color(46, 38, 40));
        g.fillRect(px + (h / 7) % 12, py + 10, 4, 2);
        if (hash(x, y, 5) % 9 == 0) { // glowing crystal
            g.setColor(new Color(110, 230, 240));
            g.fillRect(px + 6, py + 5, 3, 5);
            g.setColor(new Color(220, 255, 255));
            g.fillRect(px + 7, py + 6, 1, 2);
        }
    }

    private void drawCaveMouth(Graphics2D g, int px, int py) {
        g.setColor(new Color(24, 18, 30));
        g.fillRect(px, py, T, T);
        g.setColor(new Color(250, 250, 250)); // fangs!
        g.fillRect(px + 3, py, 2, 3);
        g.fillRect(px + 11, py, 2, 3);
    }

    // ------------------------------------------------------------------
    // Buildings
    // ------------------------------------------------------------------

    private void drawBuilding(Graphics2D g, GameMap.Building b) {
        int x = b.r.x * T;
        int y = b.r.y * T;
        int w = b.r.width * T;
        int h = b.r.height * T;
        if (b.type == 'G') {
            drawTraining(g, x, y, w, h, b.doorX() * T);
            return;
        }
        boolean poor = map.ground.equals("scrub") || map.ground.equals("sand") || map.ground.equals("cave");
        Color roof;
        Color roofDark;
        switch (b.type) {
            case 'I': roof = new Color(220, 72, 64); roofDark = new Color(136, 40, 40); break;
            case 'S': roof = new Color(72, 124, 220); roofDark = new Color(40, 66, 140); break;
            case 'B': roof = new Color(108, 108, 126); roofDark = new Color(66, 66, 82); break;
            case 'K': roof = new Color(196, 40, 56); roofDark = new Color(236, 188, 64); break;
            default:
                roof = poor ? new Color(156, 108, 74) : new Color(244, 196, 64);
                roofDark = poor ? new Color(98, 66, 48) : new Color(168, 120, 32);
        }
        Color wall = poor ? new Color(222, 200, 160) : new Color(244, 236, 220);
        Color wallDark = poor ? new Color(176, 152, 118) : new Color(210, 198, 176);
        if (b.type == 'K') {
            wall = new Color(176, 176, 196);
            wallDark = new Color(130, 130, 152);
        }
        int roofH = Math.max(T, h * 9 / 20);

        // shadow
        g.setColor(new Color(0, 0, 0, 50));
        g.fillRect(x + 3, y + h - 2, w, 4);
        // walls
        g.setColor(OUTLINE);
        g.fillRect(x + 1, y + roofH - 1, w - 2, h - roofH + 1);
        g.setColor(wall);
        g.fillRect(x + 2, y + roofH, w - 4, h - roofH - 1);
        g.setColor(wallDark);
        g.fillRect(x + 2, y + h - 4, w - 4, 3);
        // roof with cat-ear peaks at both ends
        g.setColor(OUTLINE);
        g.fillRect(x, y + 3, w, roofH - 2);
        g.setColor(roof);
        g.fillRect(x + 1, y + 4, w - 2, roofH - 5);
        g.setColor(roofDark);
        g.fillRect(x + 1, y + roofH - 4, w - 2, 2);
        for (int i = x + 4; i < x + w - 2; i += 4) {
            g.fillRect(i, y + 6 + ((i / 4) % 2) * 3, 2, 1); // shingles
        }
        int[][] ears = {{x + 2, 0}, {x + w - 8, 1}};
        for (int[] e : ears) {
            g.setColor(OUTLINE);
            g.fillPolygon(new int[] {e[0] - 1, e[0] + 3, e[0] + 7}, new int[] {y + 5, y - 2, y + 5}, 3);
            g.setColor(roof);
            g.fillPolygon(new int[] {e[0] + 1, e[0] + 3, e[0] + 5}, new int[] {y + 4, y + 1, y + 4}, 3);
            g.setColor(new Color(236, 156, 168));
            g.fillRect(e[0] + 3, y + 2, 1, 2);
        }
        if (poor && b.type == 'H') { // patched roof
            g.setColor(new Color(132, 150, 92));
            g.fillRect(x + w / 3, y + 6, 4, 3);
        }
        if (b.type == 'K') { // two towers with cat-ear spires + banners
            for (int tx : new int[] {x - 4, x + w - 14}) {
                g.setColor(OUTLINE);
                g.fillRect(tx - 1, y - 9, 20, h + 8);
                g.setColor(wall);
                g.fillRect(tx, y - 8, 18, h + 6);
                g.setColor(wallDark);
                g.fillRect(tx + 14, y - 8, 4, h + 6);
                g.setColor(new Color(196, 40, 56));
                g.fillRect(tx + 6, y + 8, 6, 14);
                g.setColor(new Color(236, 188, 64));
                g.fillRect(tx + 6, y + 8, 6, 2);
                g.fillRect(tx + 8, y + 13, 2, 4);
                for (int side = 0; side < 2; side++) {
                    int ex = tx + 1 + side * 10;
                    g.setColor(OUTLINE);
                    g.fillPolygon(new int[] {ex - 1, ex + 3, ex + 8}, new int[] {y - 8, y - 20, y - 8}, 3);
                    g.setColor(new Color(236, 188, 64));
                    g.fillPolygon(new int[] {ex + 1, ex + 3, ex + 6}, new int[] {y - 9, y - 16, y - 9}, 3);
                }
            }
        }
        // windows
        int wy = y + roofH + 3;
        g.setColor(OUTLINE);
        g.fillRect(x + 4, wy - 1, 8, 7);
        g.fillRect(x + w - 12, wy - 1, 8, 7);
        g.setColor(new Color(120, 176, 232));
        g.fillRect(x + 5, wy, 6, 5);
        g.fillRect(x + w - 11, wy, 6, 5);
        // door (bottom middle tile)
        int dx = b.doorX() * T + 3;
        int dy = y + h - 13;
        g.setColor(OUTLINE);
        g.fillRect(dx - 1, dy - 1, 12, 13);
        g.setColor(new Color(96, 64, 48));
        g.fillRect(dx, dy, 10, 12);
        g.setColor(new Color(236, 196, 88));
        g.fillRect(dx + 7, dy + 6, 2, 2);
        // paw doormat
        g.setColor(new Color(196, 120, 90));
        g.fillRect(dx, y + h, 10, 2);
        // sign icon above the door
        int sx = b.doorX() * T + 4;
        int sy = y + roofH - 9;
        g.setColor(OUTLINE);
        g.fillRect(sx - 2, sy - 1, 12, 9);
        g.setColor(new Color(250, 240, 214));
        g.fillRect(sx - 1, sy, 10, 7);
        switch (b.type) {
            case 'I': // heart
                g.setColor(new Color(220, 50, 60));
                g.fillRect(sx + 1, sy + 1, 2, 2);
                g.fillRect(sx + 5, sy + 1, 2, 2);
                g.fillRect(sx + 1, sy + 2, 6, 2);
                g.fillRect(sx + 2, sy + 4, 4, 1);
                g.fillRect(sx + 3, sy + 5, 2, 1);
                break;
            case 'S': // coin
                g.setColor(new Color(240, 190, 50));
                g.fillOval(sx + 1, sy + 1, 6, 6);
                g.setColor(new Color(180, 130, 30));
                g.fillRect(sx + 3, sy + 2, 2, 4);
                break;
            case 'B': // anvil + chimney smoke
                g.setColor(new Color(60, 60, 72));
                g.fillRect(sx, sy + 2, 8, 2);
                g.fillRect(sx + 2, sy + 4, 4, 2);
                g.setColor(new Color(120, 110, 110));
                g.fillRect(x + w - 10, y - 4, 5, 8);
                g.setColor(new Color(210, 210, 216));
                g.fillRect(x + w - 9, y - 9, 2, 2);
                g.fillRect(x + w - 7, y - 12, 2, 2);
                break;
            case 'K': // crown
                g.setColor(new Color(236, 188, 64));
                g.fillRect(sx, sy + 3, 8, 3);
                g.fillRect(sx, sy + 1, 1, 2);
                g.fillRect(sx + 3, sy + 1, 2, 2);
                g.fillRect(sx + 7, sy + 1, 1, 2);
                break;
            default: // house: paw
                g.setColor(new Color(150, 110, 80));
                g.fillRect(sx + 3, sy + 3, 3, 3);
                g.fillRect(sx + 1, sy + 1, 1, 1);
                g.fillRect(sx + 4, sy + 1, 1, 1);
                g.fillRect(sx + 7, sy + 1, 1, 1);
        }
    }

    /** Fenced dirt yard with straw practice dummies. */
    private void drawTraining(Graphics2D g, int x, int y, int w, int h, int doorLeft) {
        g.setColor(new Color(206, 174, 122));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(176, 140, 92));
        for (int k = 0; k < w * h / 60; k++) {
            int hh = hash(x + k, y, 3);
            g.fillRect(x + hh % w, y + (hh / w) % h, 2, 1);
        }
        g.setColor(new Color(150, 102, 62));
        g.fillRect(x, y, w, 2);
        int doorRight = doorLeft + T;
        g.fillRect(x, y + h - 2, doorLeft - x, 2);
        g.fillRect(doorRight, y + h - 2, x + w - doorRight, 2);
        g.fillRect(x, y, 2, h);
        g.fillRect(x + w - 2, y, 2, h);
        for (int i = 0; i < 3; i++) {
            int dx = x + w * (i + 1) / 4 - 3;
            int dy = y + 4;
            g.setColor(new Color(130, 88, 56));
            g.fillRect(dx + 2, dy + 4, 2, 9);
            g.fillRect(dx - 1, dy + 6, 8, 2);
            g.setColor(new Color(232, 206, 120));
            g.fillOval(dx, dy, 6, 6);
            g.setColor(new Color(150, 100, 60));
            g.fillRect(dx + 2, dy + 2, 2, 2);
        }
    }
}
