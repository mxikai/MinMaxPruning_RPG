package rpg.party;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;

/**
 * Console test for the party engine. Two parts:
 *   1. Minimax vs alpha-beta node counts on the same 4v4 position, depth 1..8
 *   2. A full simulated battle: enemies use alpha-beta, your party uses a
 *      simple script. Prints a turn-by-turn log.
 *
 * Run:  java -cp out rpg.party.PartyBenchmark
 */
public class PartyBenchmark {

    /** Port of Purr: your first four recruits at level 5 vs the city boss + 3 guards. */
    public static PartyRules portOfPurrBossFight() {
        Cat[] party = {
            new Cat("Jeff", CatClass.CATALYST, Trait.FIERCE, 5, 0),
            new Cat("Banana Cat", CatClass.SWORDSCAT, Trait.STURDY, 5, 0),
            new Cat("Apple Cat", CatClass.TANK, Trait.SCRAPPY, 5, 0),
            new Cat("Pop Cat", CatClass.HEALER, Trait.GUARDED, 5, 0),
        };
        Cat[] enemies = {
            new Cat("Warden Barnacle", CatClass.SWORDSCAT, Trait.NONE, 6, 0,
                    EnumSet.of(CatClass.TANK), 2.0),   // hunts Tanks
            new Cat("Royal Blade", CatClass.SWORDSCAT, Trait.NONE, 4, 0),
            new Cat("Royal Mage", CatClass.CATALYST, Trait.NONE, 4, 0),
            new Cat("Royal Medic", CatClass.HEALER, Trait.NONE, 4, 0),
        };
        return new PartyRules(party, enemies);
    }

    public static void main(String[] args) {
        int maxDepth = args.length > 0 ? Integer.parseInt(args[0]) : 7;
        PartyRules rules = portOfPurrBossFight();

        System.out.println("== The cats ==");
        for (int i = 0; i < rules.cats.length; i++) {
            System.out.println("  [" + i + "] " + (rules.side(i) == PartyRules.PLAYER ? "you   " : "enemy ")
                    + rules.cats[i]);
        }

        // ---- 1. node counts ------------------------------------------------
        // Let the battle run until it's an enemy's turn, so the AI is the one choosing.
        PartyState s = rules.start(2);
        while (rules.side(rules.actor(s)) != PartyRules.ENEMY) {
            s = rules.apply(s, rules.legalActions(s).get(0));
        }
        System.out.println();
        System.out.println("== Minimax vs alpha-beta, enemy " + rules.cats[rules.actor(s)].name + " to move ==");
        System.out.printf("%-6s %14s %14s %8s %12s %10s %10s%n",
                "depth", "minimax", "alpha-beta", "saved", "action", "mm ms", "ab ms");
        for (int d = 1; d <= maxDepth; d++) {
            PartyResult mm = new PartyMinimax(rules).chooseAction(s, d);
            PartyResult ab = new PartyAlphaBeta(rules).chooseAction(s, d);
            boolean same = mm.action.equals(ab.action) && mm.score == ab.score;
            System.out.printf("%-6d %,14d %,14d %7.1f%% %12s %10.1f %10.1f%s%n",
                    d, mm.nodes, ab.nodes, 100.0 * (mm.nodes - ab.nodes) / mm.nodes, ab.action,
                    mm.millis(), ab.millis(), same ? "" : "   <-- MISMATCH!");
        }

        // ---- 2. one simulated battle -------------------------------------
        System.out.println();
        System.out.println("== Simulated battle (enemies: alpha-beta depth 4) ==");
        simulate(rules, 4, new Random(7), true);
    }

    /** Plays one battle to the end. Returns true if the player side won. */
    public static boolean simulate(PartyRules rules, int depth, Random rng, boolean log) {
        PartyState s = rules.start(2);
        PartyAlphaBeta ai = new PartyAlphaBeta(rules);
        int turns = 0;
        while (!rules.isTerminal(s) && turns < 300) {
            int me = rules.actor(s);
            Action a = rules.side(me) == PartyRules.ENEMY
                    ? ai.chooseAction(s, depth).action
                    : scriptedPlayer(rules, s);
            double roll = 0.85 + 0.3 * rng.nextDouble();
            boolean dodged = a.target >= 0 && rules.cats[a.target].trait == Trait.LUCKY
                    && rng.nextDouble() < Trait.DODGE_CHANCE;
            PartyState next = rules.apply(s, a, roll, dodged);
            if (log) {
                System.out.println("  " + describe(rules, s, next, me, a));
            }
            s = next;
            turns++;
        }
        boolean won = !rules.sideAlive(s, PartyRules.ENEMY);
        if (log) {
            System.out.println(won ? "  -> Your party wins!" : "  -> Your party was defeated.");
        }
        return won;
    }

    /** A simple player: heal/item anyone under 40%, else hit the weakest enemy. */
    public static Action scriptedPlayer(PartyRules rules, PartyState s) {
        List<Action> legal = rules.legalActions(s);
        for (Action a : legal) {
            boolean healing = (a.type == Action.Type.SKILL && rules.cats[rules.actor(s)].cls == CatClass.HEALER)
                    || a.type == Action.Type.ITEM;
            if (healing && s.hp[a.target] * 10 < rules.cats[a.target].maxHp * 4) {
                return a;
            }
        }
        return legal.get(0); // attacks come first, weakest target first
    }

    public static String describe(PartyRules r, PartyState before, PartyState after, int me, Action a) {
        String who = r.cats[me].name;
        switch (a.type) {
            case DEFEND:
                return who + " defends.";
            case ITEM:
                return who + " uses Bread on " + r.cats[a.target].name + " (" + before.hp[a.target]
                        + " -> " + after.hp[a.target] + " HP)";
            case SKILL:
                if (r.cats[me].cls == CatClass.TANK) {
                    int total = 0;
                    for (int i = 0; i < r.cats.length; i++) {
                        if (r.side(i) != r.side(me)) {
                            total += before.hp[i] - after.hp[i];
                        }
                    }
                    return who + " taunts and bashes every enemy (" + total + " damage total)! They must target "
                            + who + " now.";
                }
                if (r.cats[me].cls == CatClass.HEALER) {
                    return who + " heals " + r.cats[a.target].name + " (" + before.hp[a.target]
                            + " -> " + after.hp[a.target] + " HP)";
                }
                return who + " uses " + r.cats[me].cls.skill + " on " + r.cats[a.target].name
                        + " for " + (before.hp[a.target] - after.hp[a.target])
                        + (after.alive(a.target) ? "" : "  KO!");
            default:
                if (r.cats[me].hunts.size() == CatClass.values().length) {
                    // Larry has a move for every class (and hits all of them twice as hard)
                    return who + " uses " + larryMove(r.cats[a.target].cls) + " on " + r.cats[a.target].name
                            + " for " + (before.hp[a.target] - after.hp[a.target])
                            + (after.alive(a.target) ? "" : "  KO!");
                }
                return who + " attacks " + r.cats[a.target].name + " for "
                        + (before.hp[a.target] - after.hp[a.target])
                        + (after.alive(a.target) ? "" : "  KO!");
        }
    }

    /** Larry's four signature moves, one for each class. */
    public static String larryMove(CatClass target) {
        switch (target) {
            case CATALYST: return "Mana Tax";       // drains a spellcaster
            case SWORDSCAT: return "Royal Parry";   // turns a blade around
            case TANK: return "Crown Crusher";      // cracks any armor
            default: return "Curfew Curse";         // shuts down healing
        }
    }
}
