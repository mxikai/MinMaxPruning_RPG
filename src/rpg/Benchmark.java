package rpg;

import rpg.ai.AlphaBeta;
import rpg.ai.BattleRules;
import rpg.ai.BattleState;
import rpg.ai.Minimax;
import rpg.ai.SearchResult;

/**
 * Console benchmark for the paper: plain minimax vs alpha-beta on the same
 * battle positions. Checks that both pick the same move and shows how many
 * nodes alpha-beta saves at each depth.
 *
 * Run:  java -cp out rpg.Benchmark
 */
public class Benchmark {

    public static void main(String[] args) {
        int maxDepth = args.length > 0 ? Integer.parseInt(args[0]) : 10;

        run("Boss, full HP, vs Long Sword (player 100 HP, 1 Bread)",
                EnemyType.HOLLOW_KING.rulesAgainst(Weapon.LONG_SWORD),
                new BattleState(100, 100, 1, 200, 2, true), maxDepth);

        run("Boss low on HP (60), 2 heals left, player at 45 HP",
                EnemyType.HOLLOW_KING.rulesAgainst(Weapon.LONG_SWORD),
                new BattleState(45, 60, 1, 60, 2, true), maxDepth);

        run("Thornling vs Spear (player 80 HP, no items)",
                EnemyType.THORNLING.rulesAgainst(Weapon.SPEAR),
                new BattleState(80, 70, 0, 100, 1, true), maxDepth);
    }

    static void run(String title, BattleRules rules, BattleState state, int maxDepth) {
        System.out.println();
        System.out.println("== " + title + " ==");
        System.out.println(state);
        System.out.printf("%-6s %14s %14s %8s %8s %10s %10s%n",
                "depth", "minimax nodes", "alpha-beta", "saved", "move", "mm ms", "ab ms");
        for (int d = 1; d <= maxDepth; d++) {
            SearchResult mm = new Minimax(rules).chooseMove(state, d);
            SearchResult ab = new AlphaBeta(rules).chooseMove(state, d);
            boolean same = mm.move == ab.move && mm.score == ab.score;
            double saved = 100.0 * (mm.nodes - ab.nodes) / mm.nodes;
            System.out.printf("%-6d %,14d %,14d %7.1f%% %8s %10.2f %10.2f%s%n",
                    d, mm.nodes, ab.nodes, saved, ab.move, mm.millis(), ab.millis(),
                    same ? "" : "   <-- MISMATCH!");
        }
    }

    /** Used by the in-game AI Lab screen. Returns {minimaxNodes, alphaBetaNodes}. */
    public static long[] compare(BattleRules rules, BattleState state, int depth) {
        SearchResult mm = new Minimax(rules).chooseMove(state, depth);
        SearchResult ab = new AlphaBeta(rules).chooseMove(state, depth);
        return new long[] {mm.nodes, ab.nodes, mm.move == ab.move ? 1 : 0};
    }
}
