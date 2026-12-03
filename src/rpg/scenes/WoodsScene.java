package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;

import rpg.Game;
import rpg.ui.Art;

/** The old couple (west): chop wood for gold, costs stamina. */
public class WoodsScene extends DialogScene {

    private static final String[] MENU = {"Chop wood", "Leave"};
    private int chopTimer;

    public WoodsScene(Game game) {
        super(game);
    }

    @Override
    public void enter() {
        say("* A wealthy elderly couple needs help with their firewood.",
            "Grandma: Chop some wood for us, dear? 50 gold a pile. (-20 stamina)");
        ask(MENU);
    }

    @Override
    protected void onChoose(int index) {
        if (index == 1) {
            game.setScene(new TownScene(game, TownScene.Spawn.HOUSE));
            return;
        }
        if (data.stamina < 20) {
            say("* You're out of stamina! Get food and drinks at the tavern to recover.");
        } else {
            data.stamina -= 20;
            data.gold += 50;
            chopTimer = 30;
            say("* CHOP! You have been rewarded with 50 gold. (Gold: " + data.gold + ")",
                "Grandpa: Would you like to help some more?");
        }
        ask(MENU);
    }

    @Override
    public void update() {
        super.update();
        if (chopTimer > 0) {
            chopTimer--;
        }
    }

    @Override
    protected void drawScene(Graphics2D g) {
        Backgrounds.outdoors(g, new Color(140, 200, 240));
        Art.building(g, 10, 30, 90, 80, new Color(220, 200, 160), new Color(160, 60, 50), null);
        Art.person(g, Art.GRANDMA, 108, 92, 1, 0);
        Art.person(g, Art.GRANDPA, 124, 92, 1, (ticks / 50) % 2);

        // woodpile
        g.setColor(new Color(140, 90, 50));
        for (int i = 0; i < 4; i++) {
            g.fillOval(150 + i * 8, 116, 8, 8);
            g.fillOval(154 + i * 8, 108, 8, 8);
        }
        // stump + you
        g.setColor(new Color(110, 70, 35));
        g.fillRect(150, 136, 20, 10);
        Art.person(g, Art.HERO, 172, 124, 1, 0);
        // axe swing
        g.setColor(new Color(200, 200, 210));
        if (chopTimer > 15) {
            g.fillRect(166, 112, 4, 6);
            g.setColor(new Color(110, 70, 35));
            g.fillRect(170, 114, 6, 2);
        } else {
            g.fillRect(160, 130, 6, 4);
            g.setColor(new Color(110, 70, 35));
            g.drawLine(166, 132, 174, 132);
            if (chopTimer > 0) {
                g.setColor(Color.WHITE);
                g.fillRect(148, 128, 2, 2);
                g.fillRect(172, 128, 2, 2);
            }
        }
    }
}
