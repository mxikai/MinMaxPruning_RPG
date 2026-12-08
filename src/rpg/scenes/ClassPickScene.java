package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import rpg.Game;
import rpg.party.CatClass;
import rpg.party.Trait;
import rpg.ui.Art;
import rpg.ui.Sprites;
import rpg.ui.Ui;
import rpg.world.Member;
import rpg.world.PartyData;

/** New game, step 2: choose your cat's class. Then the adventure starts. */
public class ClassPickScene extends Scene {

    private static final CatClass[] CLASSES = CatClass.values();
    private final String name;
    private int sel;

    public ClassPickScene(Game game, String name) {
        super(game);
        this.name = name;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (isLeft(e)) {
            sel = (sel + CLASSES.length - 1) % CLASSES.length;
        } else if (isRight(e)) {
            sel = (sel + 1) % CLASSES.length;
        } else if (isCancel(e)) {
            game.setScene(new NameScene(game));
        } else if (isConfirm(e)) {
            start(CLASSES[sel]);
        }
    }

    private void start(CatClass cls) {
        PartyData save = new PartyData();
        save.party.add(new Member(name, cls, Trait.NONE, 1, 0, true));
        game.save = save;
        save.recruit("Pop Cat"); // story recruit: your best friend from home
        MapScene town = new MapScene(game, "port_of_purr", -1, -1);
        town.withIntro("* Port of Purr. The poorest town in the whole Cat Kingdom.\n"
                + "Pop Cat: " + name + "! Warden Barnacle took the whole fish catch again. \"Taxes for King Larry,\" he says.\n"
                + "Pop Cat: The rich cats up north eat OUR fish while we eat crumbs...\n"
                + "Pop Cat: You're going to do something about it, aren't you? Then I'm coming with you!\n"
                + "* Pop Cat joined your party!\n"
                + "* Z talks and opens doors. X opens your party. M shows the world map.\n"
                + "* Find cats to recruit, train up, and take back the docks!");
        game.setScene(town);
    }

    @Override
    public void draw(Graphics2D g) {
        Ui.centered(g, "What kind of cat is " + name + "?", 160, 16, Ui.FONT, Color.WHITE);
        for (int i = 0; i < CLASSES.length; i++) {
            int cx = 46 + i * 76;
            boolean on = i == sel;
            if (!Sprites.draw(g, "Player_" + CLASSES[i].label, cx, 112, on ? 2 : 1, false)) {
                Art.cat(g, name, CLASSES[i], cx, 112, on ? 4 : 2);
            }
            Ui.centered(g, CLASSES[i].label, cx, 120, Ui.FONT, on ? Ui.YELLOW : Art.classColor(CLASSES[i]));
            if (on) {
                Ui.heart(g, cx - 3, 136);
            }
        }
        CatClass c = CLASSES[sel];
        Ui.box(g, 20, 152, 280, 62);
        Ui.paragraph(g, describe(c), 30, 160, 260, Ui.SMALL, Color.WHITE);
        Ui.centered(g, "<- ->  choose     Z  start your adventure", 160, 224, Ui.SMALL, Ui.GREY);
    }

    private static String describe(CatClass c) {
        switch (c) {
            case CATALYST: return "CATALYST - magic damage. Spell ignores defense. Fragile, but crushes Tanks.";
            case SWORDSCAT: return "SWORDSCAT - fast blade. Backstab finishes wounded foes. Hunts Catalysts.";
            case TANK: return "TANK - big HP and armor. Taunt bashes every enemy and pulls their attacks onto you.";
            default: return "HEALER - support. Heal keeps your team standing. Enemies will hunt you first!";
        }
    }
}
