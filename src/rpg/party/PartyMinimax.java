package rpg.party;

import java.util.List;

/**
 * Plain minimax for party battles. Every ply is ONE cat's action, in speed
 * order. Enemy cats are MAX, player cats are MIN. Searches every branch.
 */
public final class PartyMinimax {

    private final PartyRules rules;
    private long nodes;

    public PartyMinimax(PartyRules rules) {
        this.rules = rules;
    }

    /** Best action for whoever's turn it is (enemy maximizes, player minimizes). */
    public PartyResult chooseAction(PartyState root, int depth) {
        long start = System.nanoTime();
        nodes = 1;
        boolean max = rules.side(rules.actor(root)) == PartyRules.ENEMY;

        Action best = null;
        int bestScore = max ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (Action a : rules.legalActions(root)) {
            int score = minimax(rules.apply(root, a), depth - 1);
            if (max ? score > bestScore : score < bestScore) {
                bestScore = score;
                best = a;
            }
        }
        return new PartyResult("Minimax", best, bestScore, depth, nodes, System.nanoTime() - start);
    }

    private int minimax(PartyState s, int depth) {
        nodes++;
        if (depth == 0 || rules.isTerminal(s)) {
            return rules.evaluate(s, depth);
        }
        List<Action> actions = rules.legalActions(s);
        if (rules.side(rules.actor(s)) == PartyRules.ENEMY) {   // MAX
            int best = Integer.MIN_VALUE;
            for (Action a : actions) {
                best = Math.max(best, minimax(rules.apply(s, a), depth - 1));
            }
            return best;
        } else {                                                 // MIN
            int best = Integer.MAX_VALUE;
            for (Action a : actions) {
                best = Math.min(best, minimax(rules.apply(s, a), depth - 1));
            }
            return best;
        }
    }
}