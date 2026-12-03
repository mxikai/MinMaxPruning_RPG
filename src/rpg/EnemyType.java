package rpg;

import rpg.ai.BattleRules;

/** The enemies you can fight. searchDepth = how many turns ahead the AI looks. */
public enum EnemyType {
    THORNLING("Thornling", 100, 2, 8, 1, 20, 4, true,
            "A prickly forest critter. It does NOT like being stepped on."),
    HOLLOW_KING("The Hollow King", 200, 4, 15, 2, 40, 6, false,
            "An old ruler of the forest. Its crown is the only thing not hollow.");

    public final String label;
    public final int maxHp;
    public final int minDamage;
    public final int maxDamage;
    public final int heals;
    public final int healAmount;
    public final int searchDepth;
    public final boolean canFlee;
    public final String description;

    EnemyType(String label, int maxHp, int minDamage, int maxDamage, int heals, int healAmount,
              int searchDepth, boolean canFlee, String description) {
        this.label = label;
        this.maxHp = maxHp;
        this.minDamage = minDamage;
        this.maxDamage = maxDamage;
        this.heals = heals;
        this.healAmount = healAmount;
        this.searchDepth = searchDepth;
        this.canFlee = canFlee;
        this.description = description;
    }

    public int averageDamage() {
        return Math.round((minDamage + maxDamage) / 2f);
    }

    /** Build the battle rules for this enemy against a player holding `weapon`. */
    public BattleRules rulesAgainst(Weapon weapon) {
        return new BattleRules(GameData.MAX_HP, GameData.MAX_STAMINA, weapon.averageDamage(),
                GameData.BREAD_HEAL, maxHp, averageDamage(), healAmount);
    }
}
