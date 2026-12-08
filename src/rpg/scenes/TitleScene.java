package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.io.IOException;

import rpg.Game;
import rpg.party.PartyBenchmark;
import rpg.ui.Art;
import rpg.ui.Ui;
import rpg.world.SaveFile;

public class TitleScene extends Scene {

    private enum Option {
        START("Start"), RESUME("Resume"), SAVE("Save"), RESET("Reset"),
        TEST_BATTLE("Test Battle"), AI_LAB("AI Lab"), QUIT("Quit");

        final String label;

        Option(String label) {
            this.label = label;
        }
    }

    private final MapScene pausedMap;
    private final Option[] options;
    private int selected;
    private boolean confirmingReset;
    private boolean eraseSelected;
    private String message = "";

    public TitleScene(Game game) {
        this(game, null);
    }

    TitleScene(Game game, MapScene pausedMap) {
        super(game);
        this.pausedMap = pausedMap;
        if (pausedMap != null) {
            options = new Option[] {Option.RESUME, Option.SAVE, Option.RESET, Option.QUIT};
        } else if (SaveFile.exists()) {
            options = new Option[] {Option.RESUME, Option.RESET, Option.TEST_BATTLE, Option.AI_LAB, Option.QUIT};
        } else {
            options = new Option[] {Option.START, Option.TEST_BATTLE, Option.AI_LAB, Option.QUIT};
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (confirmingReset) {
            handleReset(e);
            return;
        }
        if (isUp(e)) {
            selected = (selected + options.length - 1) % options.length;
            message = "";
        } else if (isDown(e)) {
            selected = (selected + 1) % options.length;
            message = "";
        } else if (isCancel(e) && pausedMap != null) {
            resume();
        } else if (isConfirm(e)) {
            choose();
        }
    }

    private void choose() {
        switch (options[selected]) {
            case START:
                startNewRun();
                break;
            case RESUME:
                resume();
                break;
            case SAVE:
                try {
                    pausedMap.writeCheckpoint();
                    message = "Progress saved. You can quit or resume.";
                } catch (IOException e) {
                    message = "Couldn't save progress.";
                    System.err.println("Purrvolution save: " + e.getMessage());
                }
                break;
            case RESET:
                confirmingReset = true;
                eraseSelected = false;
                break;
            case TEST_BATTLE:
                game.setScene(new PartyBattleScene(game, PartyBenchmark.portOfPurrBossFight(), 2, 6, false,
                        "* Warden Barnacle blocks the docks with three royal guards!"));
                break;
            case AI_LAB:
                game.setScene(new AiLabScene(game));
                break;
            case QUIT:
                System.exit(0);
                break;
        }
    }

    private void resume() {
        if (pausedMap != null) {
            game.setScene(pausedMap);
            return;
        }
        try {
            SaveFile.Checkpoint checkpoint = SaveFile.read();
            data.reset();
            data.name = checkpoint.party.player().name;
            game.save = checkpoint.party;
            game.setScene(new MapScene(game, checkpoint.map, checkpoint.x, checkpoint.y));
        } catch (IOException e) {
            message = "Couldn't load the saved game.";
            System.err.println("Purrvolution load: " + e.getMessage());
        }
    }

    private void handleReset(KeyEvent e) {
        if (isLeft(e) || isRight(e)) {
            eraseSelected = !eraseSelected;
        } else if (isCancel(e) || (isConfirm(e) && !eraseSelected)) {
            confirmingReset = false;
        } else if (isConfirm(e)) {
            try {
                SaveFile.clear();
                startNewRun();
            } catch (IOException ex) {
                confirmingReset = false;
                message = "Couldn't clear the saved game.";
                System.err.println("Purrvolution reset: " + ex.getMessage());
            }
        }
    }

    private void startNewRun() {
        data.reset();
        game.save = null;
        game.setScene(new NameScene(game));
    }

    @Override
    public void draw(Graphics2D g) {
        for (int i = 0; i < 40; i++) {
            int x = (i * 73 + 11) % Game.WIDTH;
            int y = (i * 37 + 5) % 163;
            boolean on = ((ticks / 15) + i) % 5 != 0;
            g.setColor(on ? Color.WHITE : Ui.GREY);
            g.fillRect(x, y, 1, 1);
        }

        Art.larry(g, 160, 56, ticks, false);
        Ui.centered(g, "PURRVOLUTION", 160, 132, Ui.BIG, Color.WHITE);
        Ui.centered(g, "a Minimax RPG", 160, 152, Ui.SMALL, Ui.GREY);

        if (confirmingReset) {
            Ui.centered(g, "Erase progress and start over?", 160, 175, Ui.FONT, Color.WHITE);
            Ui.centered(g, "Keep Progress", 93, 198, Ui.FONT, eraseSelected ? Color.WHITE : Ui.YELLOW);
            Ui.centered(g, "Erase and Restart", 226, 198, Ui.FONT, eraseSelected ? Ui.YELLOW : Color.WHITE);
            Ui.centered(g, "Left / right   [Z] confirm   [X] back", 160, 228, Ui.SMALL, Ui.GREY);
            return;
        }

        for (int i = 0; i < options.length; i++) {
            int y = 167 + i * 11;
            String label = options[i].label;
            boolean sel = i == selected;
            Ui.centered(g, label, 160, y, Ui.FONT, sel ? Ui.YELLOW : Color.WHITE);
            if (sel) {
                Ui.heart(g, 160 - Ui.width(g, label, Ui.FONT) / 2 - 12, y + 2);
            }
        }
        if (!message.isEmpty()) {
            Ui.centered(g, message, 160, 228, Ui.SMALL, Ui.YELLOW);
        } else {
            Ui.centered(g, "Up / down   [Z] confirm", 160, 228, Ui.SMALL, Ui.GREY);
        }
    }
}
