package rpg.scenes;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import rpg.Game;
import rpg.GameData;

/** One screen of the game (title, town, tavern, battle...). */
public abstract class Scene {

    protected final Game game;
    protected final GameData data;
    protected int ticks; // frames since this scene started

    protected Scene(Game game) {
        this.game = game;
        this.data = game.data;
    }

    /** Called once when the scene becomes active. */
    public void enter() {
    }

    /** Called every frame. Subclasses that override must call super.update(). */
    public void update() {
        ticks++;
    }

    public abstract void draw(Graphics2D g);

    public void keyPressed(KeyEvent e) {
    }

    // ---- input helpers (Undertale-style: Z = confirm, X = back) ----

    protected static boolean isConfirm(KeyEvent e) {
        int k = e.getKeyCode();
        return k == KeyEvent.VK_Z || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE;
    }

    protected static boolean isCancel(KeyEvent e) {
        int k = e.getKeyCode();
        return k == KeyEvent.VK_X || k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_BACK_SPACE;
    }

    protected static boolean isUp(KeyEvent e) {
        return e.getKeyCode() == KeyEvent.VK_UP || e.getKeyCode() == KeyEvent.VK_W;
    }

    protected static boolean isDown(KeyEvent e) {
        return e.getKeyCode() == KeyEvent.VK_DOWN || e.getKeyCode() == KeyEvent.VK_S;
    }

    protected static boolean isLeft(KeyEvent e) {
        return e.getKeyCode() == KeyEvent.VK_LEFT || e.getKeyCode() == KeyEvent.VK_A;
    }

    protected static boolean isRight(KeyEvent e) {
        return e.getKeyCode() == KeyEvent.VK_RIGHT || e.getKeyCode() == KeyEvent.VK_D;
    }
}
