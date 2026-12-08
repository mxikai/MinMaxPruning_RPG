package rpg.party;

/** Each recruit has one trait: a strength and a weakness. Enemies may have NONE. */
public enum Trait {
    //          label      HP    ATK   DEF   SPD   skill  attack
    NONE("-",            1.00, 1.00, 1.00, 1.00, 1.00, 1.00),
    STURDY("Sturdy",     1.25, 1.00, 1.00, 0.85, 1.00, 1.00),
    SWIFT("Swift",       0.85, 1.00, 1.00, 1.25, 1.00, 1.00),
    FIERCE("Fierce",     1.00, 1.25, 0.85, 1.00, 1.00, 1.00),
    GUARDED("Guarded",   1.00, 0.85, 1.25, 1.00, 1.00, 1.00),
    FOCUSED("Focused",   1.00, 1.00, 1.00, 1.00, 1.30, 0.85),
    LUCKY("Lucky",       0.90, 1.00, 1.00, 1.00, 1.00, 1.00),
    SCRAPPY("Scrappy",   0.90, 1.00, 1.00, 1.00, 1.00, 1.00);

    /** Lucky cats dodge this often. */
    public static final double DODGE_CHANCE = 0.15;
    /** Scrappy cats deal this much more damage below half HP. */
    public static final double SCRAPPY_BONUS = 1.5;

    public final String label;
    public final double hp;
    public final double atk;
    public final double def;
    public final double spd;
    public final double skill;
    public final double attack;

    Trait(String label, double hp, double atk, double def, double spd, double skill, double attack) {
        this.label = label;
        this.hp = hp;
        this.atk = atk;
        this.def = def;
        this.spd = spd;
        this.skill = skill;
        this.attack = attack;
    }
}