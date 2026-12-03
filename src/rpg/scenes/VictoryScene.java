package rpg.scenes;

import java.awt.Graphics2D;

import rpg.Game;
import rpg.ui.Art;

/** After the boss: you get the crown, either by winning or by sparing him. */
public class VictoryScene extends DialogScene {

    private final boolean spared;

    public VictoryScene(Game game, boolean spared) {
        super(game);
        this.spared = spared;
    }

    @Override
    public void enter() {
        data.hasCrown = true;
        data.sparedKing = spared;
        if (spared) {
            say("* The Hollow King lowers his scepter.",
                "Hollow King: ...No one has shown me mercy in a hundred years.",
                "Hollow King: Take the crown. It was always too heavy for me anyway.",
                "* You received The Ancient Crown!",
                "* ACHIEVEMENT UNLOCKED: The Merciful Traveler");
        } else {
            say("* You have defeated the Hollow King!",
                "* You received The Ancient Crown!",
                "* ACHIEVEMENT UNLOCKED: The Ancient Crown");
        }
        then(() -> game.setScene(new TownScene(game, TownScene.Spawn.FOREST)));
    }

    @Override
    protected void drawScene(Graphics2D g) {
        Backgrounds.forest(g);
        if (spared) {
            Art.hollowKing(g, 200, 80, ticks, false, false, false);
        }
        Art.person(g, Art.HERO, 60, 100, 2, 0);
        // the crown floating above you
        int y = 80 + (int) Math.round(Math.sin(ticks * 0.1) * 2);
        g.setColor(rpg.ui.Ui.YELLOW);
        g.fillPolygon(new int[] {64, 64, 70, 76, 82, 88, 88}, new int[] {y, y - 10, y - 5, y - 13, y - 5, y - 10, y}, 7);
    }
}
