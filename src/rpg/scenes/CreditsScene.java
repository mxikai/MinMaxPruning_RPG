package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import rpg.Game;
import rpg.ui.Sprites;
import rpg.ui.Ui;
import rpg.world.Member;
import rpg.world.PartyData;

/** The end: every cat you recruited walks by, then the credits roll. */
public class CreditsScene extends Scene {

    private final List<String> lines = new ArrayList<>();
    private final List<Member> cats;
    private final MapScene map;

    public CreditsScene(Game game, MapScene map) {
        super(game);
        this.map = map;
        PartyData save = game.save;
        cats = save.all();
        int recruits = cats.size() - 1; // everyone but you
        lines.add("PURRVOLUTION");
        lines.add("");
        lines.add("The tyrant Larry is gone.");
        lines.add("North and South share the bread again.");
        lines.add("And the fish in Port of Purr are finally free.");
        lines.add("");
        lines.add("Ruler of the kingdom: " + save.player().name);
        lines.add("Cats recruited: " + recruits + " / 28");
        lines.add("Dabloons left: " + save.dabloons);
        lines.add("");
        lines.add("A game by Kate Mikaela R. Dagohoy");
        lines.add("CSC171 - Minimax with Alpha-Beta Pruning");
        lines.add("");
        lines.add("Starring Toast, Choco, Larry,");
        lines.add("and a lot of cat memes.");
        lines.add("");
        lines.add("THE END");
        lines.add("");
        lines.add("Thank you for playing! :3");
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (isConfirm(e) && ticks > 120 && scroll() >= maxScroll()) {
            game.setScene(new TitleScene(game, map));
        } else if (isConfirm(e)) {
            ticks += 120; // skip ahead
        }
    }

    private int scroll() {
        return Math.min(maxScroll(), ticks / 3);
    }

    private int maxScroll() {
        return 240 + lines.size() * 14 - 120;
    }

    @Override
    public void draw(Graphics2D g) {
        g.setColor(new Color(16, 12, 28));
        g.fillRect(0, 0, Game.WIDTH, Game.HEIGHT);
        // stars
        g.setColor(new Color(255, 255, 255, 120));
        for (int i = 0; i < 40; i++) {
            int sx = (i * 73 + 11) % Game.WIDTH;
            int sy = (i * 151 + 7) % 150;
            g.fillRect(sx, sy, 1, 1);
        }
        int y0 = 240 - scroll();
        for (int i = 0; i < lines.size(); i++) {
            int y = y0 + i * 14;
            if (y < -14 || y > 186) {
                continue;
            }
            String l = lines.get(i);
            boolean big = l.equals("PURRVOLUTION") || l.equals("THE END");
            Ui.centered(g, l, Game.WIDTH / 2, y, big ? Ui.BIG : Ui.FONT, big ? Ui.YELLOW : Color.WHITE);
        }
        // the whole team parades along the bottom
        g.setColor(new Color(60, 120, 70));
        g.fillRect(0, 222, Game.WIDTH, 18);
        int n = cats.size();
        int spacing = 26;
        int total = n * spacing + Game.WIDTH;
        int offset = (ticks / 2) % total;
        for (int i = 0; i < n; i++) {
            int x = Game.WIDTH + i * spacing - offset;
            if (x < -20 || x > Game.WIDTH + 20) {
                continue;
            }
            int bob = ((ticks / 8) + i) % 2;
            Sprites.draw(g, cats.get(i).spriteName(), x, 226 - bob, 1, true);
        }
        if (scroll() >= maxScroll()) {
            Ui.centered(g, "Z: back to the title", Game.WIDTH / 2, 205, Ui.SMALL, Ui.GREY);
        }
    }
}
