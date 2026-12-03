package rpg.scenes;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;

import rpg.Game;
import rpg.ui.Typewriter;
import rpg.ui.Ui;

/**
 * Base class for "talk + pick an option" screens (tavern, shop, woods...).
 *
 * Usage inside a subclass:
 *   say("Line one", "Line two");   // queue lines, Z goes to the next one
 *   ask("Option A", "Option B");   // then show options -> onChoose(index)
 * or
 *   say("Bye!");
 *   then(() -> game.setScene(...)); // run something after the last line
 */
public abstract class DialogScene extends Scene {

    protected final Typewriter tw = new Typewriter();
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private String[] options;
    private int selected;
    private Runnable after;

    protected DialogScene(Game game) {
        super(game);
    }

    protected void say(String... lines) {
        queue.clear();
        for (String l : lines) {
            queue.add(l);
        }
        options = null;
        after = null;
        tw.set(queue.poll());
    }

    protected void ask(String... opts) {
        options = opts;
        selected = 0;
    }

    protected void then(Runnable r) {
        after = r;
    }

    /** Called when the player picks an option. */
    protected void onChoose(int index) {
    }

    /** Draw the picture part of the screen (everything except the boxes). */
    protected abstract void drawScene(Graphics2D g);

    private boolean optionsVisible() {
        return options != null && queue.isEmpty() && tw.done();
    }

    @Override
    public void update() {
        super.update();
        tw.update();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (!tw.done()) {
            if (isConfirm(e) || isCancel(e)) {
                tw.finish();
            }
            return;
        }
        if (!queue.isEmpty()) {
            if (isConfirm(e)) {
                tw.set(queue.poll());
            }
            return;
        }
        if (options != null) {
            if (isUp(e)) {
                selected = (selected + options.length - 1) % options.length;
            } else if (isDown(e)) {
                selected = (selected + 1) % options.length;
            } else if (isConfirm(e)) {
                onChoose(selected);
            }
            return;
        }
        if (isConfirm(e) && after != null) {
            Runnable r = after;
            after = null;
            r.run();
        }
    }

    @Override
    public void draw(Graphics2D g) {
        drawScene(g);
        Ui.hud(g, data);

        // dialogue box
        Ui.box(g, 6, 160, 308, 74);
        Ui.typed(g, tw, 16, 170, 288, java.awt.Color.WHITE);
        if (tw.done() && (!queue.isEmpty() || (options == null && after != null))) {
            if ((ticks / 20) % 2 == 0) {
                Ui.text(g, "v", 300, 220, Ui.SMALL, Ui.YELLOW);
            }
        }

        // options box (right side)
        if (optionsVisible()) {
            int w = 0;
            for (String o : options) {
                w = Math.max(w, Ui.width(g, o, Ui.FONT));
            }
            w += 26;
            int h = options.length * 14 + 10;
            int x = 314 - w;
            int y = 156 - h;
            Ui.box(g, x, y, w, h);
            Ui.options(g, options, selected, x + 4, y + 6);
        }
    }
}
