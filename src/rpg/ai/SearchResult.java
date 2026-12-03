package rpg.ai;

/** What a search returns: the chosen move plus stats for the paper/demo. */
public final class SearchResult {

    public final String algorithm;
    public final Move move;
    public final int score;
    public final int depth;
    public final long nodes;
    public final long nanos;

    public SearchResult(String algorithm, Move move, int score, int depth, long nodes, long nanos) {
        this.algorithm = algorithm;
        this.move = move;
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
        return String.format("%s depth %d -> %s (score %d), %,d nodes, %.3f ms",
                algorithm, depth, move, score, nodes, millis());
    }
}
