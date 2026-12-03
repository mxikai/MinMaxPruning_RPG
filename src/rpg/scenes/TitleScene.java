package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import rpg.Game;
import rpg.ui.Art;
import rpg.ui.Ui;

public class TitleScene extends Scene {

    private static final String[] OPTIONS = {"Start", "AI Lab", "Quit"};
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
            int y = (i * 41 + 7) % 140;
            boolean on = ((ticks / 15) + i) % 5 != 0;
            g.setColor(on ? Color.WHITE : Ui.GREY);
            g.fillRect(x, y, 1, 1);
        }

        Art.hollowKing(g, 160, 70, ticks, false, false);

        Ui.centered(g, "CROWN OF THE", 160, 128, Ui.FONT, Ui.GREY);
        Ui.centered(g, "HOLLOW KING", 160, 140, Ui.BIG, Color.WHITE);

        for (int i = 0; i < OPTIONS.length; i++) {
            int y = 176 + i * 14;
            boolean sel = i == selected;
            Ui.centered(g, OPTIONS[i], 160, y, Ui.FONT, sel ? Ui.YELLOW : Color.WHITE);
            if (sel) {
                Ui.heart(g, 160 - Ui.width(g, OPTIONS[i], Ui.FONT) / 2 - 12, y + 2);
            }
        }
        Ui.centered(g, "[Z] confirm   [X] back   arrows move", 160, 228, Ui.SMALL, Ui.GREY);
    }
}
