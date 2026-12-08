package rpg.party;

import java.util.List;

/**
 * Minimax with alpha-beta pruning for party battles. Same answer as
 * PartyMinimax, far fewer nodes.
 *
 *  alpha = best score the enemy side (MAX) is already guaranteed
 *  beta  = best score the player side (MIN) is already guaranteed
 *  alpha >= beta  ->  the rest of this node's actions can't matter: prune.
 */
public final class PartyAlphaBeta {

    private final PartyRules rules;
    private long nodes;

    public PartyAlphaBeta(PartyRules rules) {
        this.rules = rules;
    }

    public PartyResult chooseAction(PartyState root, int depth) {
        long start = System.nanoTime();
        nodes = 1;
        boolean max = rules.side(rules.actor(root)) == PartyRules.ENEMY;

        Action best = null;
        int bestScore = max ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;
        for (Action a : rules.legalActions(root)) {
            int score = alphaBeta(rules.apply(root, a), depth - 1, alpha, beta);
            if (max ? score > bestScore : score < bestScore) {
                bestScore = score;
                best = a;
            }
            if (max) {
                alpha = Math.max(alpha, bestScore);
            } else {
                beta = Math.min(beta, bestScore);
            }
        }
        return new PartyResult("Alpha-beta", best, bestScore, depth, nodes, System.nanoTime() - start);
    }

    private int alphaBeta(PartyState s, int depth, int alpha, int beta) {
        nodes++;
        if (depth == 0 || rules.isTerminal(s)) {
            return rules.evaluate(s, depth);
        }
        List<Action> actions = rules.legalActions(s);
        if (rules.side(rules.actor(s)) == PartyRules.ENEMY) {   // MAX
            int best = Integer.MIN_VALUE;
            for (Action a : actions) {
                best = Math.max(best, alphaBeta(rules.apply(s, a), depth - 1, alpha, beta));
                alpha = Math.max(alpha, best);
                if (alpha >= beta) {
                    break; // the player side would never allow this
                }
            }
            return best;
        } else {                                                 // MIN
            int best = Integer.MAX_VALUE;
            for (Action a : actions) {
                best = Math.min(best, alphaBeta(rules.apply(s, a), depth - 1, alpha, beta));
                beta = Math.min(beta, best);
                if (alpha >= beta) {
                    break; // the enemy side already has something better
                }
            }
            return best;
        }
    }
}