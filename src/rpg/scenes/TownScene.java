package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

import rpg.Game;
import rpg.ui.Art;
import rpg.ui.Ui;

/**
 * The town hub. Walk around with the arrow keys / WASD and walk into a door.
 *
 *   North = Tavern, West = Old couple, East = Guild, South = Forest
 */
public class TownScene extends Scene {

    /** Where to put the player when arriving in town. */
    public enum Spawn { TAVERN, HOUSE, GUILD, FOREST }

    private static final double SPEED = 1.4;

    // buildings (solid)
    private static final Rectangle TAVERN = new Rectangle(112, 22, 96, 60);
    private static final Rectangle HOUSE = new Rectangle(14, 96, 76, 56);
    private static final Rectangle GUILD = new Rectangle(230, 96, 76, 56);
    private static final Rectangle WELL = new Rectangle(52, 40, 20, 18);
    private static final Rectangle[] SOLIDS = {TAVERN, HOUSE, GUILD, WELL};

    // door trigger zones (just below each door)
    private static final Rectangle TAVERN_DOOR = new Rectangle(150, 80, 20, 6);
    private static final Rectangle HOUSE_DOOR = new Rectangle(42, 150, 20, 6);
    private static final Rectangle GUILD_DOOR = new Rectangle(258, 150, 20, 6);

    // the gap in the trees at the bottom that leads to the forest
    private static final int PATH_LEFT = 136;
    private static final int PATH_RIGHT = 168;

    private double px;
    private double py;
    private boolean moving;
    private String hint = "Walk into a door to go inside.";

    public TownScene(Game game, Spawn spawn) {
        super(game);
        switch (spawn) {
            case HOUSE:
                px = 44;
                py = 160;
                break;
            case GUILD:
                px = 260;
                py = 160;
                break;
            case FOREST:
                px = 152;
                py = 196;
                break;
            default:
                px = 152;
                py = 90;
        }
    }

    /** The player's feet: the part that collides with things. */
    private Rectangle feet(double x, double y) {
        return new Rectangle((int) x + 3, (int) y + 10, 10, 6);
    }

    private boolean blocked(double x, double y) {
        boolean onPath = x >= PATH_LEFT && x <= PATH_RIGHT;
        if (x < 6 || x > 298 || y < 14 || y > (onPath ? 230 : 206)) {
            return true;
        }
        Rectangle f = feet(x, y);
        for (Rectangle r : SOLIDS) {
            if (r.intersects(f)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void update() {
        super.update();
        double dx = 0;
        double dy = 0;
        if (game.isHeld(KeyEvent.VK_LEFT) || game.isHeld(KeyEvent.VK_A)) dx -= SPEED;
        if (game.isHeld(KeyEvent.VK_RIGHT) || game.isHeld(KeyEvent.VK_D)) dx += SPEED;
        if (game.isHeld(KeyEvent.VK_UP) || game.isHeld(KeyEvent.VK_W)) dy -= SPEED;
        if (game.isHeld(KeyEvent.VK_DOWN) || game.isHeld(KeyEvent.VK_S)) dy += SPEED;
        moving = dx != 0 || dy != 0;

        // move one axis at a time so you can slide along walls
        if (!blocked(px + dx, py)) px += dx;
        if (!blocked(px, py + dy)) py += dy;

        Rectangle f = feet(px, py);
        if (f.intersects(TAVERN_DOOR)) {
            game.setScene(new TavernScene(game));
        } else if (f.intersects(HOUSE_DOOR)) {
            game.setScene(new WoodsScene(game));
        } else if (f.intersects(GUILD_DOOR)) {
            game.setScene(new ShopScene(game));
        } else if (py > 222) {
            game.setScene(new ForestScene(game));
        }

        if (data.hasCrown) {
            hint = "You have the crown! Bring it to the tavern.";
        }
    }

    @Override
    public void draw(Graphics2D g) {
        // grass
        g.setColor(new Color(90, 170, 72));
        g.fillRect(0, 0, 320, 240);
        g.setColor(new Color(74, 145, 60));
        for (int i = 0; i < 90; i++) {
            g.fillRect((i * 53 + 17) % 320, (i * 29 + 11) % 240, 2, 1);
        }

        // dirt roads
        Color dirt = new Color(205, 170, 110);
        g.setColor(dirt);
        g.fillRect(146, 78, 28, 162);  // tavern -> forest
        g.fillRect(40, 160, 248, 22);   // house <-> guild
        g.fillRect(42, 150, 20, 12);
        g.fillRect(258, 150, 20, 12);
        g.setColor(dirt.darker());
        for (int i = 0; i < 30; i++) {
            g.fillRect(150 + (i * 7) % 20, 84 + i * 5, 1, 1);
        }

        // buildings
        Art.building(g, TAVERN.x, TAVERN.y, TAVERN.width, TAVERN.height,
                new Color(200, 140, 80), new Color(170, 50, 50), "TAVERN");
        Art.building(g, HOUSE.x, HOUSE.y, HOUSE.width, HOUSE.height,
                new Color(220, 200, 160), new Color(90, 110, 170), "HOUSE");
        Art.building(g, GUILD.x, GUILD.y, GUILD.width, GUILD.height,
                new Color(150, 150, 165), new Color(60, 60, 80), "GUILD");

        // well
        g.setColor(new Color(130, 130, 140));
        g.fillRect(WELL.x, WELL.y + 6, WELL.width, 12);
        g.setColor(new Color(40, 80, 140));
        g.fillRect(WELL.x + 3, WELL.y + 8, WELL.width - 6, 4);
        g.setColor(new Color(110, 70, 35));
        g.fillRect(WELL.x, WELL.y - 2, 2, 10);
        g.fillRect(WELL.x + WELL.width - 2, WELL.y - 2, 2, 10);
        g.fillRect(WELL.x - 2, WELL.y - 4, WELL.width + 4, 3);

        // tree border (with a gap at the bottom for the forest path)
        for (int x = -4; x < 320; x += 14) {
            if (x + 16 < PATH_LEFT || x > PATH_RIGHT + 16) {
                Art.tree(g, x, 222);
            }
        }
        for (int y = 14; y < 220; y += 16) {
            Art.tree(g, -10, y);
            Art.tree(g, 314, y);
        }
        Ui.text(g, "FOREST", 140, 226, Ui.SMALL, Color.WHITE);

        // player (feet-sorted so we walk in front of things)
        int bob = moving && (ticks / 8) % 2 == 0 ? 1 : 0;
        Art.person(g, Art.HERO, (int) px, (int) py, 1, bob);

        Ui.hud(g, data);
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 14, Ui.width(g, hint, Ui.SMALL) + 8, 11);
        Ui.text(g, hint, 4, 15, Ui.SMALL, Color.WHITE);
    }
}
