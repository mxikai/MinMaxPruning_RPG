package rpg.party;

/** What a party search returns: the chosen action plus stats for the paper/demo. */
public final class PartyResult {

    public final String algorithm;
    public final Action action;
    public final int score;
    public final int depth;
    public final long nodes;
    public final long nanos;

    public PartyResult(String algorithm, Action action, int score, int depth, long nodes, long nanos) {
        this.algorithm = algorithm;
        this.action = action;
        this.score = score;
        this.depth = depth;
        this.nodes = nodes;
        this.nanos = nanos;
    }

    public double millis() {
        return nanos / 1_000_000.0;
    }

    @Override
    public String toString() {
        return String.format("%s depth %d -> %s (score %d), %,d nodes, %.2f ms",
                algorithm, depth, action, score, nodes, millis());
    }
}