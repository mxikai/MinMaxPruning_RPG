package rpg;

/** The player's progress. Shared by every scene. */
public class GameData {

    public static final int MAX_HP = 100;
    public static final int MAX_STAMINA = 100;
    public static final int BREAD_HEAL = 30;

    public String name;
    public int hp;
    public int stamina;
    public int gold;
    public int bread;
    public Weapon weapon;
    public boolean hasCrown;
    public boolean sparedKing;
    public boolean hadBreakfast;

    public GameData() {
        reset();
    }

    public void reset() {
        name = "Traveler";
        hp = MAX_HP;
        stamina = MAX_STAMINA;
        gold = 500;
        bread = 1;
        weapon = Weapon.STICK;
        hasCrown = false;
        sparedKing = false;
        hadBreakfast = false;
    }

    public void heal(int amount) {
        hp = Math.min(MAX_HP, hp + amount);
    }

    public void rest(int amount) {
        stamina = Math.min(MAX_STAMINA, stamina + amount);
    }
}
