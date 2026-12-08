package rpg.party;

/**
 * A snapshot of a party battle: only the things that change during a fight.
 * Cat stats are fixed, so they live in PartyRules, not here. That keeps
 * copying a state (which the search does at every node) cheap.
 *
 * Cats are numbered 0..n-1: the player's cats first, then the enemies.
 */
public final class PartyState {

    public final int[] hp;
    public final boolean[] defending;
    /** Which cat is taunting for each side (0 = player, 1 = enemy), or -1. */
    public final int[] taunter;
    /** Position in the turn order of the cat whose turn it is. */
    public int turnPos;
    /** Healing items the player has left (Bread). */
    public int items;

    // One bit per cat. Clears after that cat takes its next action.
    private int larryHexes;

    public boolean isLarryHexed(int cat) {
        return (larryHexes & (1 << cat)) != 0;
    }

    void hexByLarry(int cat) {
        larryHexes |= 1 << cat;
    }

    void clearLarryHex(int cat) {
        larryHexes &= ~(1 << cat);
    }

    public PartyState(int[] hp, int items) {
        this.hp = hp.clone();
        this.defending = new boolean[hp.length];
        this.taunter = new int[] {-1, -1};
        this.items = items;
    }

    private PartyState(PartyState o) {
        hp = o.hp.clone();
        defending = o.defending.clone();
        taunter = o.taunter.clone();
        turnPos = o.turnPos;
        items = o.items;
        larryHexes = o.larryHexes;
    }

    public PartyState copy() {
        return new PartyState(this);
    }

    public boolean alive(int i) {
        return hp[i] > 0;
    }
}