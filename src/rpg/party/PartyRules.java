package rpg.party;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * The rules of a party battle: turn order, legal actions, what an action
 * does, and how good a position is for the ENEMY side (the evaluation).
 *
 * The game and the AI share these rules. The search plays every hit at its
 * EXPECTED damage; the game passes in a real roll instead.
 */
public final class PartyRules {

    public static final int PLAYER = 0;
    public static final int ENEMY = 1;
    public static final int WIN_SCORE = 100_000;

    /** Every hit is multiplied by this. Higher = shorter, less grindy battles. */
    public static final double DAMAGE_SCALE = 1.5;

    /** Tank's Taunt also bashes EVERY enemy for this much of its attack. */
    public static final double TAUNT_BASH = 0.6;

    /** Items heal this fraction of max HP. */
    public static final double ITEM_HEAL = 0.40;

    public final Cat[] cats;
    public final int numPlayers;
    /** Cat indices sorted by speed, fastest first (ties: player first). */
    public final int[] order;

    private final double enemyDamageScale;

    public PartyRules(Cat[] players, Cat[] enemies) {
        this(players, enemies, 1.0);
    }

    public PartyRules(Cat[] players, Cat[] enemies, double enemyDamageScale) {
        this.enemyDamageScale = enemyDamageScale;
        numPlayers = players.length;
        cats = new Cat[players.length + enemies.length];
        System.arraycopy(players, 0, cats, 0, players.length);
        System.arraycopy(enemies, 0, cats, players.length, enemies.length);
        Integer[] idx = new Integer[cats.length];
        for (int i = 0; i < idx.length; i++) {
            idx[i] = i;
        }
        Arrays.sort(idx, Comparator.comparingInt((Integer i) -> -cats[i].spd).thenComparingInt(i -> i));
        order = new int[idx.length];
        for (int i = 0; i < idx.length; i++) {
            order[i] = idx[i];
        }
    }

    /** The starting state: everyone at full HP, fastest living cat to act. */
    public PartyState start(int items) {
        int[] hp = new int[cats.length];
        for (int i = 0; i < hp.length; i++) {
            hp[i] = cats[i].maxHp;
        }
        return new PartyState(hp, items);
    }

    /**
     * Start with the HP each cat has right now (from the map), not full HP.
     * Knocked-out cats (0 HP) stay out; the fastest LIVING cat goes first.
     */
    public PartyState start(int[] hp, int items) {
        PartyState s = new PartyState(hp, items);
        s.turnPos = 0;
        while (!s.alive(order[s.turnPos])) {
            s.turnPos++;
        }
        return s;
    }

    public int side(int i) {
        return i < numPlayers ? PLAYER : ENEMY;
    }

    /** The cat whose turn it is. */
    public int actor(PartyState s) {
        return order[s.turnPos];
    }

    public boolean sideAlive(PartyState s, int side) {
        for (int i = 0; i < cats.length; i++) {
            if (side(i) == side && s.alive(i)) {
                return true;
            }
        }
        return false;
    }

    public boolean isTerminal(PartyState s) {
        return !sideAlive(s, PLAYER) || !sideAlive(s, ENEMY);
    }

    // ------------------------------------------------------------------
    // Legal actions
    // ------------------------------------------------------------------

    /**
     * Every action the current cat can take. The order matters for
     * alpha-beta (good moves first = more pruning): attacks on the weakest
     * targets first, then skills, items, and Defend last.
     */
    public List<Action> legalActions(PartyState s) {
        List<Action> out = new ArrayList<>();
        if (isTerminal(s)) {
            return out;
        }
        int me = actor(s);
        Cat c = cats[me];
        int mySide = side(me);
        List<Integer> foes = targetsFor(s, 1 - mySide);
        List<Integer> hurtAllies = hurtAllies(s, mySide);

        boolean larry = mySide == ENEMY && c.isBoss() && "Larry".equals(c.name);
        for (int t : foes) {
            Action.Type type = larry ? Action.Type.larryMoveFor(cats[t].cls) : Action.Type.ATTACK;
            out.add(new Action(type, t));
        }
        switch (c.cls) {
            case CATALYST:
            case SWORDSCAT:
                for (int t : foes) {
                    out.add(new Action(Action.Type.SKILL, t));
                }
                break;
            case TANK:
                if (s.taunter[mySide] != me) {
                    out.add(new Action(Action.Type.SKILL, me));
                }
                break;
            case HEALER:
                if (!s.isLarryHexed(me)) {
                    for (int t : hurtAllies) {
                        out.add(new Action(Action.Type.SKILL, t));
                    }
                }
                break;
            default:
        }
        if (mySide == PLAYER && s.items > 0) {
            for (int t : hurtAllies) {
                out.add(new Action(Action.Type.ITEM, t));
            }
        }
        out.add(new Action(Action.Type.DEFEND, -1));
        return out;
    }

    /** Living cats on a side that can be hit: only the taunter, if one is up. */
    private List<Integer> targetsFor(PartyState s, int side) {
        List<Integer> list = new ArrayList<>();
        int t = s.taunter[side];
        if (t >= 0 && s.alive(t)) {
            list.add(t);
            return list;
        }
        for (int i = 0; i < cats.length; i++) {
            if (side(i) == side && s.alive(i)) {
                list.add(i);
            }
        }
        list.sort(Comparator.comparingInt(i -> s.hp[i])); // weakest first
        return list;
    }

    private List<Integer> hurtAllies(PartyState s, int side) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < cats.length; i++) {
            if (side(i) == side && s.alive(i) && s.hp[i] < cats[i].maxHp) {
                list.add(i);
            }
        }
        list.sort(Comparator.comparingInt(i -> s.hp[i])); // most hurt first
        return list;
    }

    // ------------------------------------------------------------------
    // Applying an action
    // ------------------------------------------------------------------

    /** Apply with EXPECTED damage. This is what the search uses. */
    public PartyState apply(PartyState s, Action a) {
        return apply(s, a, 1.0, false, true);
    }

    /**
     * Apply with a real roll (the game uses this).
     * @param roll   damage multiplier: random spread, or the FIGHT timing bar
     * @param dodged true if a Lucky target dodged this hit
     */
    public PartyState apply(PartyState s, Action a, double roll, boolean dodged) {
        return apply(s, a, roll, dodged, false);
    }

    private PartyState apply(PartyState s, Action a, double roll, boolean dodged, boolean expected) {
        PartyState n = s.copy();
        int me = actor(s);
        Cat c = cats[me];
        int mySide = side(me);

        n.clearLarryHex(me);
        // last turn's Defend and Taunt wear off when this cat acts again
        n.defending[me] = false;
        if (n.taunter[mySide] == me) {
            n.taunter[mySide] = -1;
        }

        switch (a.type) {
            case ATTACK:
                hit(n, me, a.target, c.atk * c.trait.attack, false, roll, dodged, expected);
                break;
            case MANA_TAX:
            case CURFEW_CURSE:
                hit(n, me, a.target, c.atk * c.trait.attack, false, roll, dodged, expected);
                if (n.alive(a.target) && n.hp[a.target] < s.hp[a.target]) {
                    n.hexByLarry(a.target);
                }
                break;
            case ROYAL_PARRY:
                hit(n, me, a.target, c.atk * 0.75 * c.trait.attack, false, roll, dodged, expected);
                n.defending[me] = true;
                break;
            case CROWN_CRUSHER:
                hit(n, me, a.target, c.atk * 0.70 * c.trait.attack, true, roll, dodged, expected);
                break;
            case SKILL:
                if (c.cls == CatClass.CATALYST) {          // Spell: ignores defense
                    double mult = s.isLarryHexed(me) ? 0.6 : 1.2;
                    hit(n, me, a.target, c.atk * mult * c.trait.skill, true, roll, dodged, expected);
                } else if (c.cls == CatClass.SWORDSCAT) {  // Backstab: big vs. wounded
                    double mult = s.hp[a.target] * 2 < cats[a.target].maxHp ? 2.0 : 0.9;
                    hit(n, me, a.target, c.atk * mult * c.trait.skill, false, roll, dodged, expected);
                } else if (c.cls == CatClass.TANK) {       // Taunt: bash everyone + draw fire
                    n.taunter[mySide] = me;
                    for (int t = 0; t < cats.length; t++) {
                        if (side(t) != mySide && n.alive(t)) {
                            hit(n, me, t, c.atk * TAUNT_BASH * c.trait.skill, false, roll, false, expected);
                        }
                    }
                } else {                                    // Heal
                    double mult = a.target == me ? 1.0 : 1.5;
                    int amount = (int) Math.round(c.atk * mult * c.trait.skill);
                    n.hp[a.target] = Math.min(cats[a.target].maxHp, n.hp[a.target] + amount);
                }
                break;
            case DEFEND:
                n.defending[me] = true;
                break;
            case ITEM:
                int amount = (int) Math.round(cats[a.target].maxHp * ITEM_HEAL);
                n.hp[a.target] = Math.min(cats[a.target].maxHp, n.hp[a.target] + amount);
                n.items--;
                break;
            default:
        }
        // a knocked-out taunter stops taunting
        for (int side = 0; side < 2; side++) {
            if (n.taunter[side] >= 0 && !n.alive(n.taunter[side])) {
                n.taunter[side] = -1;
            }
        }
        advanceTurn(n);
        return n;
    }

        /**
     * MERCY: the current cat spares enemy `target`, which leaves the battle.
     * (The scene only allows this when the target is at 25% HP or less.)
     */
    public PartyState spare(PartyState s, int target) {
        PartyState n = s.copy();
        int me = actor(s);
        n.clearLarryHex(me);
        n.defending[me] = false;
        if (n.taunter[side(me)] == me) {
            n.taunter[side(me)] = -1;
        }
        n.hp[target] = 0;
        if (n.taunter[side(target)] == target) {
            n.taunter[side(target)] = -1;
        }
        advanceTurn(n);
        return n;
    }
    
    /** Damage from attacker `a` to target `t`. */
    public int damage(PartyState s, int a, int t, double power, boolean ignoreDef, double roll,
                      boolean dodged, boolean expected) {
        Cat atk = cats[a];
        Cat def = cats[t];
        double dmg = power * DAMAGE_SCALE;
        if (side(a) == ENEMY) {
            dmg *= enemyDamageScale;
        }
        if (!ignoreDef) {
            // armor grows with the attacker's level too, so defense matters
            // the same amount at level 5 and at level 35
            double pierce = 20.0 * (1 + 0.08 * (atk.level - 1));
            dmg *= pierce / (pierce + def.def);
        }
        if (atk.hunts.contains(def.cls)) {
            dmg *= 2.0;                       // boss hunt replaces the class counter
        } else if (atk.cls.beats(def.cls)) {
            dmg *= 1.5;                       // counter loop
        }
        if (atk.trait == Trait.SCRAPPY && s.hp[a] * 2 < atk.maxHp) {
            dmg *= Trait.SCRAPPY_BONUS;
        }
        if (s.defending[t]) {
            dmg *= 0.5;
        }
        if (def.trait == Trait.LUCKY) {
            if (expected) {
                dmg *= 1 - Trait.DODGE_CHANCE; // on average
            } else if (dodged) {
                return 0;
            }
        }
        dmg *= roll;
        return Math.max(1, (int) Math.round(dmg));
    }

    private void hit(PartyState n, int a, int t, double power, boolean ignoreDef, double roll,
                     boolean dodged, boolean expected) {
        int dmg = damage(n, a, t, power, ignoreDef, roll, dodged, expected);
        n.hp[t] = Math.max(0, n.hp[t] - dmg);
    }

    /** Move to the next living cat in the turn order. */
    private void advanceTurn(PartyState n) {
        if (isTerminal(n)) {
            return;
        }
        do {
            n.turnPos = (n.turnPos + 1) % order.length;
        } while (!n.alive(order[n.turnPos]));
    }

    // ------------------------------------------------------------------
    // Evaluation (from the ENEMY side's point of view: enemy = MAX)
    // ------------------------------------------------------------------

    /**
     *  - Win/loss: +-WIN_SCORE, plus depthLeft so faster wins score higher.
     *  - Otherwise: each cat's HP as a % of its max, weighted by class
     *    (a healer's HP matters more than a tank's), enemies minus players.
     *  - A knocked-out cat is worth an extra 30 x its weight.
     *  - Each item the player still holds counts against the enemy.
     */
    public int evaluate(PartyState s, int depthLeft) {
        if (!sideAlive(s, PLAYER)) {
            return WIN_SCORE + depthLeft;
        }
        if (!sideAlive(s, ENEMY)) {
            return -WIN_SCORE - depthLeft;
        }
        double score = 0;
        for (int i = 0; i < cats.length; i++) {
            double w = cats[i].cls.weight * (cats[i].isBoss() ? 2 : 1);
            double value = 100.0 * s.hp[i] / cats[i].maxHp + (s.alive(i) ? 30 : 0);
            score += side(i) == ENEMY ? w * value : -w * value;
        }
        score -= s.items * 15;
        return (int) Math.round(score);
    }
}