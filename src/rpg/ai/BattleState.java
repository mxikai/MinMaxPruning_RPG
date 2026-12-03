package rpg.ai;

/**
 * A snapshot of a battle: everything the search needs to know, nothing else.
 *
 * The search never changes a state in place. BattleRules.apply() always
 * returns a new copy, so every node in the game tree is its own state.
 */
public final class BattleState {

    public int playerHp;
    public int playerStamina;
    public int playerItems;        // healing items (Bread) left
    public boolean playerDefending; // halves the next enemy attack

    public int enemyHp;
    public int enemyHeals;          // heals the enemy has left
    public boolean enemyDefending;  // halves the next player attack

    public boolean enemyTurn;       // whose turn it is (MAX = enemy, MIN = player)

    public BattleState(int playerHp, int playerStamina, int playerItems,
                       int enemyHp, int enemyHeals, boolean enemyTurn) {
        this.playerHp = playerHp;
        this.playerStamina = playerStamina;
        this.playerItems = playerItems;
        this.enemyHp = enemyHp;
        this.enemyHeals = enemyHeals;
        this.enemyTurn = enemyTurn;
    }

    public BattleState copy() {
        BattleState c = new BattleState(playerHp, playerStamina, playerItems,
                                        enemyHp, enemyHeals, enemyTurn);
        c.playerDefending = playerDefending;
        c.enemyDefending = enemyDefending;
        return c;
    }

    @Override
    public String toString() {
        return String.format("[%s turn] player HP %d ST %d items %d%s | enemy HP %d heals %d%s",
                enemyTurn ? "enemy" : "player",
                playerHp, playerStamina, playerItems, playerDefending ? " (defending)" : "",
                enemyHp, enemyHeals, enemyDefending ? " (defending)" : "");
    }
}
