package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import rpg.Game;
import rpg.party.PartyBenchmark;
import rpg.ui.Art;
import rpg.ui.Ui;

public class TitleScene extends Scene {

    private static final String[] OPTIONS = {"Start", "Test Battle", "AI Lab", "Quit"};
    private int selected;

    public TitleScene(Game game) {
        super(game);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (isUp(e)) {
            selected = (selected + OPTIONS.length - 1) % OPTIONS.length;
        } else if (isDown(e)) {
            selected = (selected + 1) % OPTIONS.length;
        } else if (isConfirm(e)) {
            if (selected == 0) {
                data.reset();
                game.setScene(new NameScene(game));
            } else if (selected == 1) {
                game.setScene(new PartyBattleScene(game, PartyBenchmark.portOfPurrBossFight(), 2, 6, false,
                        "* Warden Barnacle blocks the docks with three royal guards!"));
            } else if (selected == 2) {
                game.setScene(new AiLabScene(game));
            } else {
                System.exit(0);
            }
        }
    }

    @Override
    public void draw(Graphics2D g) {
        // twinkling stars
        for (int i = 0; i < 40; i++) {
            int x = (i * 73 + 11) % 320;
            int y = 174 + i * 12;
            boolean on = ((ticks / 15) + i) % 5 != 0;
            g.setColor(on ? Color.WHITE : Ui.GREY);
            g.fillRect(x, y, 1, 1);
        }

        Art.larry(g, 160, 56, ticks, false);

        Ui.centered(g, "PURRVOLUTION", 160, 136, Ui.BIG, Color.WHITE);
        Ui.centered(g, "a Minimax RPG", 160, 158, Ui.SMALL, Ui.GREY);

        for (int i = 0; i < OPTIONS.length; i++) {
            int y = 180 + i * 13;
            boolean sel = i == selected;
            Ui.centered(g, OPTIONS[i], 160, y, Ui.FONT, sel ? Ui.YELLOW : Color.WHITE);
            if (sel) {
                Ui.heart(g, 160 - Ui.width(g, OPTIONS[i], Ui.FONT) / 2 - 12, y + 2);
            }
        }
        Ui.centered(g, "[Z] confirm   [X] back   arrows move", 160, 228, Ui.SMALL, Ui.GREY);
    }
}
