package rpg.party;

/**
 * The four classes. Base stats are for level 1; Cat.java scales them up.
 *
 * Counter loop (attacker deals x1.5 to the class it beats):
 *   Catalyst -> Tank -> Swordscat -> Catalyst.   Healer beats nobody.
 */
public enum CatClass {
    //          label        HP  ATK DEF SPD  skill       AI weight
    CATALYST("Catalyst",     70, 16,  6, 10, "Spell",    1.2),
    SWORDSCAT("Swordscat",   80, 13,  8, 16, "Backstab", 1.0),
    TANK("Tank",            130,  9, 18,  6, "Taunt",    0.8),
    HEALER("Healer",         90, 10, 10, 11, "Heal",     1.4);

    public final String label;
    public final int baseHp;
    public final int baseAtk;
    public final int baseDef;
    public final int baseSpd;
    public final String skill;
    /** How much the AI cares about this class's HP (healers matter most). */
    public final double weight;

    CatClass(String label, int hp, int atk, int def, int spd, String skill, double weight) {
        this.label = label;
        this.baseHp = hp;
        this.baseAtk = atk;
        this.baseDef = def;
        this.baseSpd = spd;
        this.skill = skill;
        this.weight = weight;
    }

    /** True if this class deals bonus damage to the other one. */
    public boolean beats(CatClass other) {
        return (this == CATALYST && other == TANK)
                || (this == TANK && other == SWORDSCAT)
                || (this == SWORDSCAT && other == CATALYST);
    }
}