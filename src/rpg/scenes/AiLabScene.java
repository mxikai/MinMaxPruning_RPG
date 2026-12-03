package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import rpg.EnemyType;
import rpg.Game;
import rpg.Weapon;
import rpg.ai.AlphaBeta;
import rpg.ai.BattleRules;
import rpg.ai.BattleState;
import rpg.ai.Minimax;
import rpg.ai.SearchResult;
import rpg.ui.Ui;

/**
 * Demo screen for the presentation: minimax vs alpha-beta node counts on
 * the same position, depth 1 to 9. Left/right changes the scenario.
 */
public class AiLabScene extends Scene {

    private static final int MAX_DEPTH = 9;

    private static final String[] NAMES = {
        "Boss full HP vs Long Sword",
        "Boss at 60 HP, player at 45 HP",
        "Thornling vs Spear",
    };

    private int scenario;
    private SearchResult[] mm;
    private SearchResult[] ab;

    public AiLabScene(Game game) {
        super(game);
    }

    @Override
    public void enter() {
        compute();
    }

    private void compute() {
        BattleRules rules;
        BattleState state;
        if (scenario == 0) {
            rules = EnemyType.HOLLOW_KING.rulesAgainst(Weapon.LONG_SWORD);
            state = new BattleState(100, 100, 1, 200, 2, true);
        } else if (scenario == 1) {
            rules = EnemyType.HOLLOW_KING.rulesAgainst(Weapon.LONG_SWORD);
            state = new BattleState(45, 60, 1, 60, 2, true);
        } else {
            rules = EnemyType.THORNLING.rulesAgainst(Weapon.SPEAR);
            state = new BattleState(80, 70, 0, 100, 1, true);
        }
        mm = new SearchResult[MAX_DEPTH + 1];
        ab = new SearchResult[MAX_DEPTH + 1];
        for (int d = 1; d <= MAX_DEPTH; d++) {
            mm[d] = new Minimax(rules).chooseMove(state, d);
            ab[d] = new AlphaBeta(rules).chooseMove(state, d);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (isLeft(e)) {
            scenario = (scenario + NAMES.length - 1) % NAMES.length;
            compute();
        } else if (isRight(e)) {
            scenario = (scenario + 1) % NAMES.length;
            compute();
        } else if (isCancel(e) || isConfirm(e)) {
            game.setScene(new TitleScene(game));
        }
    }

    @Override
    public void draw(Graphics2D g) {
        Ui.centered(g, "AI LAB: MINIMAX vs ALPHA-BETA", 160, 6, Ui.FONT, Ui.YELLOW);
        Ui.centered(g, "< " + NAMES[scenario] + " >", 160, 20, Ui.FONT, Color.WHITE);

        int y = 38;
        Ui.text(g, "depth  minimax  alpha-beta  saved  move   same?", 12, y, Ui.SMALL, Ui.GREY);
        long max = mm[MAX_DEPTH].nodes;
        for (int d = 1; d <= MAX_DEPTH; d++) {
            int ry = y + d * 18;
            double saved = 100.0 * (mm[d].nodes - ab[d].nodes) / mm[d].nodes;
            boolean same = mm[d].move == ab[d].move && mm[d].score == ab[d].score;
            String row = String.format("%3d   %8d  %8d    %4.0f%%  %-6s %s",
                    d, mm[d].nodes, ab[d].nodes, saved, ab[d].move, same ? "yes" : "NO");
            Ui.text(g, row, 12, ry - 6, Ui.SMALL, Color.WHITE);
            // bars: grey = minimax, yellow = alpha-beta (log scale so small depths show)
            int wm = barWidth(mm[d].nodes, max);
            int wa = barWidth(ab[d].nodes, max);
            g.setColor(Ui.GREY);
            g.fillRect(12, ry + 3, wm, 3);
            g.setColor(Ui.YELLOW);
            g.fillRect(12, ry + 7, wa, 3);
        }
        Ui.text(g, "grey = minimax nodes   yellow = alpha-beta nodes (log scale)", 12, 222, Ui.SMALL, Ui.GREY);
        Ui.text(g, "[<- ->] scenario   [Z] back", 12, 231, Ui.SMALL, Ui.GREY);
    }

    private int barWidth(long nodes, long max) {
        return (int) (290 * Math.log(nodes + 1) / Math.log(max + 1));
    }
}
