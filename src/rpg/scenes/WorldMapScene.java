package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

import rpg.Game;
import rpg.ui.Ui;

/** Press M: shows the kingdom map from assets/maps/world.png. */
public class WorldMapScene extends Scene {

    private static BufferedImage image;
    private final Scene back;
    private final String here;

    public WorldMapScene(Game game, Scene back, String here) {
        super(game);
        this.back = back;
        this.here = here;
        if (image == null) {
            try {
                image = ImageIO.read(new File("assets/maps/world.png"));
            } catch (Exception e) {
                System.out.println("[WorldMap] Put your world map at assets/maps/world.png");
            }
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (isConfirm(e) || isCancel(e) || e.getKeyCode() == KeyEvent.VK_M) {
            game.setScene(back);
        }
    }

    @Override
    public void draw(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, Game.WIDTH, Game.HEIGHT);
        if (image != null) {
            int size = 228;
            Ui.hiResImage(image, (Game.WIDTH - size) / 2, 2, size, size); // sharp, full resolution
        } else {
            Ui.centered(g, "(No world map yet: assets/maps/world.png)", 160, 110, Ui.FONT, Ui.GREY);
        }
        Ui.centered(g, "You are in: " + here + "     [M] close", 160, 231, Ui.SMALL, Color.WHITE);
    }
}
