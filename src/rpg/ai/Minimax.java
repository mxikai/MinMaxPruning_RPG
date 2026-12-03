package rpg.ai;

import java.util.List;

/**
 * Plain minimax. Searches EVERY branch down to the depth limit.
 *
 * The enemy is MAX (wants a high score), the player is MIN (wants a low
 * score). The enemy assumes the player always picks the move that is worst
 * for the enemy, and picks the move with the best worst case.
 */
public final class Minimax {

    private final BattleRules rules;
    private long nodes;

    public Minimax(BattleRules rules) {
        this.rules = rules;
    }

    /** Pick the enemy's move. Must be called on the enemy's turn. */
    public SearchResult chooseMove(BattleState root, int depth) {
        long start = System.nanoTime();
        nodes = 1; // the root

        Move bestMove = null;
        int bestScore = Integer.MIN_VALUE;
        for (Move m : rules.legalMoves(root)) {
            int score = minimax(rules.apply(root, m), depth - 1);
            if (score > bestScore) { // strict '>' so ties keep the first move
                bestScore = score;
                bestMove = m;
            }
        }
        return new SearchResult("Minimax", bestMove, bestScore, depth, nodes, System.nanoTime() - start);
    }

    private int minimax(BattleState s, int depth) {
        nodes++;
        if (depth == 0 || rules.isTerminal(s)) {
            return rules.evaluate(s, depth);
        }
        List<Move> moves = rules.legalMoves(s);
        if (s.enemyTurn) {                     // MAX node
            int best = Integer.MIN_VALUE;
            for (Move m : moves) {
                best = Math.max(best, minimax(rules.apply(s, m), depth - 1));
            }
            return best;
        } else {                               // MIN node
            int best = Integer.MAX_VALUE;
            for (Move m : moves) {
                best = Math.min(best, minimax(rules.apply(s, m), depth - 1));
            }
            return best;
        }
    }
}
