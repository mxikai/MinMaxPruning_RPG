package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import rpg.Game;
import rpg.ui.Ui;

public class GameOverScene extends Scene {

    public GameOverScene(Game game) {
        super(game);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (ticks > 60 && isConfirm(e)) {
            game.setScene(new TitleScene(game));
        }
    }

    @Override
    public void draw(Graphics2D g) {
        // a cracked heart
        int cx = 160;
        int cy = 70;
        g.setColor(Ui.RED);
        g.fillOval(cx - 22, cy - 14, 24, 22);
        g.fillOval(cx - 2, cy - 14, 24, 22);
        g.fillPolygon(new int[] {cx - 21, cx + 21, cx}, new int[] {cy + 2, cy + 2, cy + 26}, 3);
        g.setColor(Color.BLACK);
        g.drawLine(cx, cy - 8, cx - 4, cy);
        g.drawLine(cx - 4, cy, cx + 3, cy + 8);
        g.drawLine(cx + 3, cy + 8, cx - 1, cy + 22);

        int alpha = Math.min(255, ticks * 4);
        Ui.centered(g, "GAME OVER", 160, 118, Ui.BIG, new Color(255, 255, 255, alpha));
        if (ticks > 60) {
            Ui.centered(g, "You died! Better luck next time, " + data.name + ".", 160, 156, Ui.FONT, Color.WHITE);
            Ui.centered(g, "[Z] back to title", 160, 200, Ui.SMALL, Ui.GREY);
        }
    }
}
