package rpg.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.function.IntConsumer;

/**
 * A talk box that any scene can pop up: lines of text (Z for the next one),
 * then optionally a list of choices.
 *
 *   box.say("Hello!", "Want some Bread?");
 *   box.ask(choice -> { ... }, "Yes", "No");     // after the lines, pick one
 *   box.then(() -> { ... });                     // or: run this after the lines
 */
public final class DialogBox {

    private final Typewriter tw = new Typewriter();
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private String[] options;
    private int selected;
    private int quantity;
    private int quantityLimit;
    private int unitPrice;
    private IntConsumer onChoose;
    private Runnable after;
    private boolean open;
    private int ticks;

    public boolean isOpen() {
        return open;
    }

    public DialogBox say(String... lines) {
        queue.clear();
        for (String l : lines) {
            queue.add(l);
        }
        options = null;
        quantityLimit = 0;
        onChoose = null;
        after = null;
        tw.set(queue.poll());
        open = true;
        return this;
    }

    public DialogBox ask(IntConsumer choose, String... opts) {
        return ask(0, choose, opts);
    }

    public DialogBox ask(int defaultChoice, IntConsumer choose, String... opts) {
        options = opts;
        selected = defaultChoice;
        onChoose = choose;
        return this;
    }

        /** Show a quantity picker. The callback gets zero when the player cancels. */
    public DialogBox askQuantity(int price, int limit, IntConsumer choose) {
        quantity = 1;
        unitPrice = price;
        quantityLimit = limit;
        onChoose = choose;
        tw.finish();
        return this;
    }

    public DialogBox then(Runnable r) {
        after = r;
        return this;
    }

    public void close() {
        open = false;
    }

    private boolean optionsVisible() {
        return options != null && queue.isEmpty() && tw.done();
    }

    public void update() {
        ticks++;
        tw.update();
    }

    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        boolean confirm = k == KeyEvent.VK_Z || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE;
        boolean cancel = k == KeyEvent.VK_X || k == KeyEvent.VK_ESCAPE;
        if (!tw.done()) {
            if (confirm || cancel) {
                tw.finish();
            }
            return;
        }
        if (!queue.isEmpty()) {
            if (confirm) {
                tw.set(queue.poll());
            }
            return;
        }
        if (quantityLimit > 0) {
            if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A) {
                quantity = Math.max(1, quantity - 1);
            } else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) {
                quantity = Math.min(quantityLimit, quantity + 1);
            } else if (confirm || cancel) {
                quantityLimit = 0;
                open = false;
                onChoose.accept(cancel ? 0 : quantity);
            }
            return;
        }
        if (options != null) {
            if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) {
                selected = (selected + options.length - 1) % options.length;
            } else if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) {
                selected = (selected + 1) % options.length;
            } else if (confirm) {
                open = false;
                onChoose.accept(selected);
            } else if (cancel) {
                open = false;
                onChoose.accept(options.length - 1); // X = the last option (usually "Leave")
            }
            return;
        }
        if (confirm || cancel) {
            open = false;
            if (after != null) {
                Runnable r = after;
                after = null;
                r.run();
            }
        }
    }

    public void draw(Graphics2D g) {
        if (!open) {
            return;
        }
        Ui.box(g, 6, 168, 308, 66);
        Ui.typed(g, tw, 16, 175, 288, Color.WHITE);
        if (quantityLimit > 0) {
            Ui.text(g, "< " + quantity + " >   Total: " + (quantity * unitPrice) + " Dabloons",
                    16, 194, Ui.FONT, Ui.YELLOW);
            Ui.text(g, "Left/Right amount   Z buy   X back", 16, 216, Ui.SMALL, Ui.GREY);
            return;
        }
        if (tw.done() && options == null && (ticks / 20) % 2 == 0) {
            Ui.text(g, "v", 302, 222, Ui.SMALL, Ui.YELLOW);
        }
        if (optionsVisible()) {
            int w = 0;
            for (String o : options) {
                w = Math.max(w, Ui.width(g, o, Ui.FONT));
            }
            w += 26;
            int h = options.length * 14 + 10;
            Ui.box(g, 314 - w, 164 - h, w, h);
            Ui.options(g, options, selected, 318 - w, 170 - h);
        }
    }
}
