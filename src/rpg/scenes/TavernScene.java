package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;

import rpg.Game;
import rpg.ui.Art;

public class TavernScene extends DialogScene {

    private static final String[] MENU = {
        "Drink  10G", "Meal   50G", "Bread  30G", "Give treasure", "Leave"
    };

    public TavernScene(Game game) {
        super(game);
    }

    @Override
    public void enter() {
        if (!data.hadBreakfast) {
            data.hadBreakfast = true;
            data.heal(100);
            data.rest(100);
            say("Innkeeper: There you are, " + data.name + "! One special breakfast, as promised.",
                "* You ate the special breakfast. You feel ready for anything.",
                "Innkeeper: The Guild sells weapons to the EAST. The old couple to the WEST pays for help.",
                "Innkeeper: And the forest is SOUTH... but they say a king without a heart lives there.",
                "Innkeeper: Bring me his crown and I'll make you breakfast every day! Now, what can I get you?");
        } else {
            say("Innkeeper: Hello, traveler! What can I get you?");
        }
        ask(MENU);
    }

    private void menu(String line) {
        say(line);
        ask(MENU);
    }

    @Override
    protected void onChoose(int index) {
        switch (index) {
            case 0:
                if (data.gold < 10) {
                    menu("Innkeeper: You're a little short on gold, dear.");
                } else {
                    data.gold -= 10;
                    data.heal(5);
                    data.rest(25);
                    menu("* You feel very refreshed. (+5 HP, +25 stamina)");
                }
                break;
            case 1:
                if (data.gold < 50) {
                    menu("Innkeeper: You're a little short on gold, dear.");
                } else {
                    data.gold -= 50;
                    data.heal(50);
                    data.rest(10);
                    menu("* Your hunger has been satisfied. (+50 HP, +10 stamina)");
                }
                break;
            case 2:
                if (data.gold < 30) {
                    menu("Innkeeper: You're a little short on gold, dear.");
                } else {
                    data.gold -= 30;
                    data.bread++;
                    menu("* You got a Bread for the road. Use it in battle with ITEM. (Bread: " + data.bread + ")");
                }
                break;
            case 3:
                if (data.hasCrown) {
                    game.setScene(new EndingScene(game));
                } else {
                    menu("Innkeeper: Come back when you've got the treasure!");
                }
                break;
            default:
                game.setScene(new TownScene(game, TownScene.Spawn.TAVERN));
        }
    }

    @Override
    protected void drawScene(Graphics2D g) {
        Backgrounds.woodenRoom(g, new Color(150, 100, 60));
        // shelves with bottles
        g.setColor(new Color(90, 55, 30));
        g.fillRect(20, 40, 150, 4);
        g.fillRect(20, 70, 150, 4);
        Color[] bottles = {new Color(80, 160, 90), new Color(170, 60, 60), new Color(90, 110, 190), new Color(220, 180, 70)};
        for (int i = 0; i < 9; i++) {
            g.setColor(bottles[i % bottles.length]);
            g.fillRect(26 + i * 16, 28, 6, 12);
            g.fillRect(28 + i * 16, 24, 2, 4);
            g.fillRect(30 + i * 16, 58, 8, 12);
        }
        // innkeeper behind the counter
        Art.person(g, Art.INNKEEPER, 64, 62, 3, (ticks / 40) % 2);
        // counter
        g.setColor(new Color(120, 75, 40));
        g.fillRect(0, 104, 200, 22);
        g.setColor(new Color(150, 95, 50));
        g.fillRect(0, 104, 200, 4);
        // mug
        g.setColor(new Color(230, 230, 230));
        g.fillRect(150, 94, 10, 10);
        g.fillRect(160, 97, 3, 5);
        g.setColor(new Color(240, 200, 80));
        g.fillRect(151, 95, 8, 3);
    }
}
