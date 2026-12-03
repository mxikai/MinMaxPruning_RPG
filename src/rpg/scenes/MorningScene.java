package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;

import rpg.Game;
import rpg.ui.Art;
import rpg.ui.Ui;

/** The opening scene from the original game: the innkeeper wakes you up. */
public class MorningScene extends DialogScene {

    private static final String[] CHOICES = {"Go down to the tavern", "Lie some more"};
    private boolean inBed = true;

    public MorningScene(Game game) {
        super(game);
    }

    @Override
    public void enter() {
        say("Innkeeper: Awaken, traveler! Today's your first day of work at the guild.",
            data.name + ": Already...?",
            "Innkeeper: Yes, yes. Come down to the tavern, I've got a special breakfast for you!",
            data.name + ": Ugh...",
            "* What would you like to do?");
        ask(CHOICES);
    }

    @Override
    protected void onChoose(int index) {
        if (index == 0) {
            inBed = false;
            game.setScene(new TavernScene(game));
        } else {
            say(data.name + ": ...I should really get up.");
            ask(CHOICES);
        }
    }

    @Override
    protected void drawScene(Graphics2D g) {
        Backgrounds.bedroom(g, ticks);
        if (inBed) {
            // you, with the blanket pulled up to your chin
            Art.person(g, Art.HERO, 28, 70, 2, 0);
            g.setColor(new Color(60, 110, 180));
            g.fillRect(24, 84, 104, 26);
            String z = (ticks / 30) % 2 == 0 ? "z" : "Z";
            Ui.text(g, z, 48 + (ticks / 30) % 2 * 6, 64 - (ticks / 30) % 2 * 6, Ui.FONT, Color.WHITE);
        }
        Art.person(g, Art.INNKEEPER, 150, 62, 3, 0);
    }
}
