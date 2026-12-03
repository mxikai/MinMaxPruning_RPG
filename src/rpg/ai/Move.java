package rpg.ai;

/**
 * Every action a fighter can take on its turn.
 *
 * Enemy moves:  ATTACK, DEFEND, HEAL
 * Player moves: ATTACK, DEFEND, ITEM
 */
public enum Move {
    ATTACK("Attack"),
    DEFEND("Defend"),
    HEAL("Heal"),
    ITEM("Item");

    public final String label;

    Move(String label) {
        this.label = label;
    }
}
