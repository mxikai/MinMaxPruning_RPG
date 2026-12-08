package rpg.world;

import rpg.party.Cat;
import rpg.party.CatClass;
import rpg.party.Trait;

/** One cat you own: its progress lives here between battles. */
public final class Member {

    public static final int MAX_STAMINA = 100;

    public final String name;
    public CatClass cls;
    public final Trait trait;
    public final boolean isPlayer;
    public int level;
    public int exp;
    public int weaponTier;
    public int hp;
    public int stamina = MAX_STAMINA;

    public Member(String name, CatClass cls, Trait trait, int level, int weaponTier, boolean isPlayer) {
        this.name = name;
        this.cls = cls;
        this.trait = trait;
        this.level = level;
        this.weaponTier = weaponTier;
        this.isPlayer = isPlayer;
        this.hp = maxHp();
    }

    /** Battle stats for this cat right now. */
    public Cat toCat() {
        Cat c = new Cat(name, cls, trait, level, weaponTier);
        c.sprite = spriteName();
        return c;
    }

    public String spriteName() {
        if (!isPlayer) {
            return name;
        }
        return "Player_" + cls.label;
    }

    public int maxHp() {
        return new Cat(name, cls, trait, level, weaponTier).maxHp;
    }

    /** EXP needed to go from this level to the next (design doc 7.7). */
    public int expToNext() {
        return 50 * level;
    }

    /** Adds EXP. Returns how many levels were gained. */
    public int gainExp(int amount) {
        int before = level;
        int oldMax = maxHp();
        exp += amount;
        while (exp >= expToNext()) {
            exp -= expToNext();
            level++;
        }
        if (level != before && hp > 0) {
            hp += maxHp() - oldMax; // new max HP is added on top
        }
        return level - before;
    }

    /** Your own cat can switch class at a training ground: back to level 1. */
    public void changeClass(CatClass newClass) {
        cls = newClass;
        level = 1;
        exp = 0;
        weaponTier = 0;
        hp = maxHp();
    }

    public void fullHeal() {
        hp = maxHp();
        stamina = MAX_STAMINA;
    }
}
