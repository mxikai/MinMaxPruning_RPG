package rpg.ai;

import java.util.List;

/**
 * Minimax with alpha-beta pruning. Returns the SAME move and score as plain
 * minimax, but skips branches that can't change the answer.
 *
 *  alpha = the best score MAX (enemy) is already guaranteed on this path
 *  beta  = the best score MIN (player) is already guaranteed on this path
 *
 * When alpha >= beta, the other side would never let the game reach this
 * node, so the remaining children are pruned (not searched).
 */
public final class AlphaBeta {

    private final BattleRules rules;
    private long nodes;

    public AlphaBeta(BattleRules rules) {
        this.rules = rules;
    }

    /** Pick the enemy's move. Must be called on the enemy's turn. */
    public SearchResult chooseMove(BattleState root, int depth) {
        long start = System.nanoTime();
        nodes = 1; // the root

        Move bestMove = null;
        int bestScore = Integer.MIN_VALUE;
        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;
        for (Move m : rules.legalMoves(root)) {
            int score = alphaBeta(rules.apply(root, m), depth - 1, alpha, beta);
            if (score > bestScore) {
                bestScore = score;
                bestMove = m;
            }
            alpha = Math.max(alpha, bestScore);
        }
        return new SearchResult("Alpha-beta", bestMove, bestScore, depth, nodes, System.nanoTime() - start);
    }

    private int alphaBeta(BattleState s, int depth, int alpha, int beta) {
        nodes++;
        if (depth == 0 || rules.isTerminal(s)) {
            return rules.evaluate(s, depth);
        }
        List<Move> moves = rules.legalMoves(s);
        if (s.enemyTurn) {                     // MAX node
            int best = Integer.MIN_VALUE;
            for (Move m : moves) {
                best = Math.max(best, alphaBeta(rules.apply(s, m), depth - 1, alpha, beta));
                alpha = Math.max(alpha, best);
                if (alpha >= beta) {
                    break; // beta cut-off: the player would never allow this
                }
            }
            return best;
        } else {                               // MIN node
            int best = Integer.MAX_VALUE;
            for (Move m : moves) {
                best = Math.min(best, alphaBeta(rules.apply(s, m), depth - 1, alpha, beta));
                beta = Math.min(beta, best);
                if (alpha >= beta) {
                    break; // alpha cut-off: the enemy already has something better
                }
            }
            return best;
        }
    }
}
