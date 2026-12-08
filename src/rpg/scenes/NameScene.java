package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import rpg.Game;
import rpg.ui.Art;
import rpg.ui.Ui;

/** "Hello traveler! What is your name?" */
public class NameScene extends Scene {

    private static final int MAX = 10;
    private final StringBuilder name = new StringBuilder();

    public NameScene(Game game) {
        super(game);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        char c = e.getKeyChar();
        if (k == KeyEvent.VK_ESCAPE) {
            game.setScene(new TitleScene(game));
        } else if (k == KeyEvent.VK_ENTER) {
            if (name.length() > 0) {
                data.name = name.toString();
                game.setScene(new ClassPickScene(game, name.toString()));
            }
        } else if (k == KeyEvent.VK_BACK_SPACE) {
            if (name.length() > 0) {
                name.setLength(name.length() - 1);
            }
        } else if (name.length() < MAX && (Character.isLetterOrDigit(c) || c == ' ')) {
            name.append(c);
        }
    }

    @Override
    public void draw(Graphics2D g) {
        if (!rpg.ui.Sprites.draw(g, "Player", 160, 84, 2, false)) {
            Art.cat(g, "Player", rpg.party.CatClass.CATALYST, 160, 84, 3);
        }
        Ui.centered(g, "Hello traveler! What is your name?", 160, 100, Ui.FONT, Color.WHITE);

        String shown = name.toString() + ((ticks / 20) % 2 == 0 ? "_" : " ");
        Ui.box(g, 90, 120, 140, 24);
        Ui.centered(g, shown, 160, 127, Ui.FONT, Ui.YELLOW);

        Ui.centered(g, "Type your name, then press ENTER", 160, 160, Ui.SMALL, Ui.GREY);
    }
}
