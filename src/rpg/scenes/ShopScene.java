package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;

import rpg.Game;
import rpg.Weapon;
import rpg.ui.Art;

/** The Guild (east): buy weapons. */
public class ShopScene extends DialogScene {

    private static final Weapon[] STOCK = {Weapon.SWORD, Weapon.LONG_SWORD, Weapon.BOW, Weapon.SPEAR};
    private final String[] menu;

    public ShopScene(Game game) {
        super(game);
        menu = new String[STOCK.length + 1];
        for (int i = 0; i < STOCK.length; i++) {
            menu[i] = String.format("%-10s %3dG", STOCK[i].label, STOCK[i].price);
        }
        menu[STOCK.length] = "Leave";
    }

    @Override
    public void enter() {
        say("Guildmaster: Welcome to the Guild! A " + data.weapon.label
                + " won't scare anything. Take a look.");
        ask(menu);
    }

    @Override
    protected void onChoose(int index) {
        if (index == STOCK.length) {
            game.setScene(new TownScene(game, TownScene.Spawn.GUILD));
            return;
        }
        Weapon w = STOCK[index];
        if (data.weapon == w) {
            say("Guildmaster: You're already holding one of those.");
        } else if (data.gold < w.price) {
            say("Guildmaster: Not enough gold. The old couple to the west pays for firewood.");
        } else {
            data.gold -= w.price;
            data.weapon = w;
            say("* You got the " + w.label + "! (Damage " + w.minDamage + "-" + w.maxDamage + ")",
                "Guildmaster: Try it out on monsters!");
        }
        ask(menu);
    }

    @Override
    protected void drawScene(Graphics2D g) {
        Backgrounds.woodenRoom(g, new Color(95, 95, 110));
        // weapon rack
        g.setColor(new Color(90, 55, 30));
        g.fillRect(10, 24, 170, 60);
        g.setColor(new Color(200, 200, 210));
        // sword
        g.fillRect(24, 32, 3, 40);
        g.fillRect(19, 64, 13, 3);
        // long sword
        g.fillRect(58, 28, 3, 48);
        g.fillRect(52, 68, 15, 3);
        // bow
        g.setColor(new Color(170, 120, 60));
        g.drawArc(86, 30, 20, 46, 90, 180);
        g.drawArc(87, 30, 20, 46, 90, 180);
        g.setColor(Color.WHITE);
        g.drawLine(96, 31, 96, 75);
        // spear
        g.setColor(new Color(170, 120, 60));
        g.fillRect(138, 36, 3, 44);
        g.setColor(new Color(200, 200, 210));
        g.fillPolygon(new int[] {134, 139, 145}, new int[] {38, 26, 38}, 3);

        Art.person(g, Art.GUILDMASTER, 60, 70, 3, 0);
        g.setColor(new Color(80, 60, 50));
        g.fillRect(0, 110, 200, 18);
    }
}
