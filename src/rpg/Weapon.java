package rpg;

/** Weapons sold at the Guild. Damage is rolled between min and max. */
public enum Weapon {
    STICK("Stick", 0, 1, 5),
    SWORD("Sword", 100, 6, 30),
    LONG_SWORD("Long Sword", 200, 10, 50),
    BOW("Bow", 150, 12, 26),
    SPEAR("Spear", 150, 8, 40);

    public final String label;
    public final int price;
    public final int minDamage;
    public final int maxDamage;

    Weapon(String label, int price, int minDamage, int maxDamage) {
        this.label = label;
        this.price = price;
        this.minDamage = minDamage;
        this.maxDamage = maxDamage;
    }

    /** The damage the AI plans with (it can't plan around dice rolls). */
    public int averageDamage() {
        return Math.round((minDamage + maxDamage) / 2f);
    }
}
