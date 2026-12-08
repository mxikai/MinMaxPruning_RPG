package rpg.party;

import java.util.EnumSet;

/**
 * One cat (or boss) and its stats for a battle. Stats never change during a
 * battle; only HP and status do, and those live in PartyState.
 */
public final class Cat {

    public final String name;
    public final CatClass cls;
    public final Trait trait;
    public final int level;
    public final int weaponTier;  // +0 .. +5
    /** Classes this cat deals double damage to (city bosses, Larry). Usually empty. */
    public final EnumSet<CatClass> hunts;

    /** Which sprite to draw (usually the name; the player's cat uses Player_<Class>). */
    public String sprite;

    public final int maxHp;
    public final int atk;
    public final int def;
    public final int spd;

    /** A normal cat: stats come from class + trait + level + weapon. */
    public Cat(String name, CatClass cls, Trait trait, int level, int weaponTier) {
        this(name, cls, trait, level, weaponTier, EnumSet.noneOf(CatClass.class), 1.0);
    }

    /**
     * A boss: same formula, times a size multiplier (bosses are beefier),
     * and a set of classes it hunts for double damage.
     */
    public Cat(String name, CatClass cls, Trait trait, int level, int weaponTier,
               EnumSet<CatClass> hunts, double bossSize) {
        this.name = name;
        this.cls = cls;
        this.trait = trait;
        this.level = level;
        this.weaponTier = weaponTier;
        this.hunts = hunts;
        this.sprite = name;
        double grow = 1 + 0.08 * (level - 1);     // +8% per level
        double weapon = 1 + 0.10 * weaponTier;    // +10% attack per upgrade
        this.maxHp = (int) Math.round(cls.baseHp * grow * trait.hp * bossSize);
        this.atk = (int) Math.round(cls.baseAtk * grow * weapon * trait.atk * Math.sqrt(bossSize));
        this.def = (int) Math.round(cls.baseDef * grow * trait.def);
        this.spd = (int) Math.round(cls.baseSpd * grow * trait.spd);
    }

    public boolean isBoss() {
        return !hunts.isEmpty();
    }

    @Override
    public String toString() {
        return String.format("%s (Lv%d %s %s%s) HP %d ATK %d DEF %d SPD %d",
                name, level, trait.label, cls.label, weaponTier > 0 ? " +" + weaponTier : "",
                maxHp, atk, def, spd);
    }
}