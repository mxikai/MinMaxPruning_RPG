package rpg;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.Timer;

import rpg.scenes.Scene;
import rpg.scenes.TitleScene;
import rpg.ui.Ui;

/**
 * The game loop and the screen.
 *
 * Everything is drawn onto a small 320x240 image, which is then blown up 3x
 * with nearest-neighbour scaling. That's what makes it look like pixel art,
 * even the text.
 *
 * Instead of each screen calling the next one (like the old text version did),
 * there is ONE current Scene. Every frame we call scene.update() and
 * scene.draw(). Changing screens = setScene(new SomethingScene(...)).
 */
public class Game extends JPanel {

    public static final int WIDTH = 320;
    public static final int HEIGHT = 240;
    public static final int SCALE = 3;

    public final GameData data = new GameData();
    /** Your run in the new game (party, Dabloons, flags). Made by ClassPickScene. */
    public rpg.world.PartyData save;

    private final BufferedImage screen = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
    private final boolean[] held = new boolean[512];
    private Scene scene;
    private Timer timer;

    public Game() {
        setPreferredSize(new Dimension(WIDTH * SCALE, HEIGHT * SCALE));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false); // so TAB reaches the game
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() < held.length) {
                    held[e.getKeyCode()] = true;
                }
                scene.keyPressed(e);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() < held.length) {
                    held[e.getKeyCode()] = false;
                }
            }
        });
        setScene(new TitleScene(this));
    }

    /** ~60 frames per second. */
    public void start() {
        timer = new Timer(16, e -> {
            scene.update();
            repaint();
        });
        timer.start();
        requestFocusInWindow();
    }

    public void setScene(Scene next) {
        scene = next;
        next.enter();
    }

    public Scene getScene() {
        return scene;
    }

    public boolean isHeld(int keyCode) {
        return keyCode < held.length && held[keyCode];
    }

    /** Draw the current scene onto the small 320x240 screen image. */
    public BufferedImage renderFrame() {
        Ui.beginFrame();
        Graphics2D g = screen.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, WIDTH, HEIGHT);
        scene.draw(g);
        g.dispose();
        return screen;
    }

        @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        BufferedImage frame = renderFrame();
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(frame, 0, 0, getWidth(), getHeight(), null);
        Ui.flushText(g2, SCALE); // text goes on top, at full resolution
    }

    /** The whole screen (art + text) as a 960x720 image. Handy for screenshots. */
    public BufferedImage screenshot() {
        BufferedImage frame = renderFrame();
        BufferedImage big = new BufferedImage(WIDTH * SCALE, HEIGHT * SCALE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = big.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(frame, 0, 0, big.getWidth(), big.getHeight(), null);
        Ui.flushText(g2, SCALE);
        g2.dispose();
        return big;
    }
}
