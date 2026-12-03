package rpg.scenes;

import java.awt.Graphics2D;

import rpg.EnemyType;
import rpg.Game;
import rpg.ui.Art;

/** The forest (south): where the battles start. */
public class ForestScene extends DialogScene {

    public ForestScene(Game game) {
        super(game);
    }

    @Override
    public void enter() {
        if (data.hasCrown) {
            say("* The forest is calm now. Bring the crown to the tavern!");
            ask("Leave");
        } else {
            say("* You have strayed into the forest. The scenery here is quite nice.",
                "* Be alert, " + data.name + "! There is a monster up ahead!");
            ask("Fight", "Run");
        }
    }

    @Override
    protected void onChoose(int index) {
        if (!data.hasCrown && index == 0) {
            game.setScene(new BattleScene(game, EnemyType.THORNLING));
        } else {
            game.setScene(new TownScene(game, TownScene.Spawn.FOREST));
        }
    }

    @Override
    protected void drawScene(Graphics2D g) {
        Backgrounds.forest(g);
        Art.person(g, Art.HERO, 60, 116, 2, 0);
        if (!data.hasCrown) {
            // glowing eyes in the bushes
            if ((ticks / 50) % 4 != 0) {
                g.setColor(rpg.ui.Ui.YELLOW);
                g.fillRect(150, 118, 3, 2);
                g.fillRect(158, 118, 3, 2);
            }
        }
    }
}
