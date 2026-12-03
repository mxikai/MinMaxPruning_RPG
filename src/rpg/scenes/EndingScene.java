package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;

import rpg.Game;
import rpg.ui.Art;
import rpg.ui.Ui;

/** The original ending: premium breakfast forever. */
public class EndingScene extends DialogScene {

    private boolean theEnd;

    public EndingScene(Game game) {
        super(game);
    }

    @Override
    public void enter() {
        String extra = data.sparedKing
                ? "Innkeeper: And you didn't even hurt the poor old king? What a kind soul!"
                : "Innkeeper: You actually beat the Hollow King? Incredible!";
        say("Innkeeper: Oh my, traveler! You have obtained The Ancient Crown!!",
            extra,
            data.name + ": So? Do I get the premium breakfast every day now?",
            "Innkeeper: You deserve it, young one! All your morning cravings shall be pleasantly fulfilled!",
            data.name + ": :D");
        then(() -> {
            theEnd = true;
            say("THE END\n\nEnjoy your special custom breakfast! :D");
            then(() -> game.setScene(new TitleScene(game)));
        });
    }

    @Override
    protected void drawScene(Graphics2D g) {
        if (theEnd) {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, 320, 160);
            Ui.centered(g, "THE END", 160, 60, Ui.BIG, Color.WHITE);
            Art.person(g, Art.HERO, 136, 96, 2, (ticks / 20) % 2);
            return;
        }
        Backgrounds.woodenRoom(g, new Color(150, 100, 60));
        Art.person(g, Art.INNKEEPER, 40, 62, 3, (ticks / 15) % 2);
        Art.person(g, Art.HERO, 130, 62, 3, 0);
        // table with a huge breakfast
        g.setColor(new Color(120, 75, 40));
        g.fillRect(20, 108, 180, 18);
        g.setColor(Color.WHITE);
        g.fillOval(60, 98, 30, 10);
        g.fillOval(110, 98, 30, 10);
        g.setColor(Ui.YELLOW);
        g.fillOval(70, 100, 8, 5);
        g.setColor(new Color(200, 120, 60));
        g.fillRect(116, 100, 18, 4);
    }
}
