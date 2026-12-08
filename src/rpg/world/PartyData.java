package rpg.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything about your run: your cats, Dabloons, items, and story flags. */
public final class PartyData {

    public static final int PARTY_SIZE = 4;
    public static final int EXP_POTION_WINS = 3;

    /** Up to 4 cats who fight, in party menu order. */
    public final List<Member> party = new ArrayList<>();
    /** Everyone else you've recruited. */
    public final List<Member> bench = new ArrayList<>();

    public int dabloons = 100;
    public int bread = 2;
    /** Wild wins left on the current EXP Potion. Zero means no active boost. */
    public int expBoostWins;

    /** One-time things that happened: "chest:route1:5:7", "boss:Warden Barnacle", ... */
    public final Set<String> flags = new HashSet<>();
    /** Sidequest progress, e.g. "wins:Jeff" -> battles won since accepting. */
    public final Map<String, Integer> counters = new HashMap<>();

    /** Where you wake up after losing (the last inn you used). */
    public String respawnMap = "port_of_purr";
    public int respawnX = -1;
    public int respawnY = -1;

    /** The character created at the start, even when benched. */
    public Member player() {
        return all().stream()
                .filter(cat -> cat.isPlayer)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The starter cat is missing."));
    }

    /** The cat walking on the map: the first party cat still standing. */
    public Member leader() {
        for (Member m : party) {
            if (m.hp > 0) {
                return m;
            }
        }
        return party.get(0);
    }

    public boolean owns(String name) {
        for (Member m : all()) {
            if (m.name.equals(name)) {
                return true;
            }
        }
        return false;
    }

    public List<Member> all() {
        List<Member> list = new ArrayList<>(party);
        list.addAll(bench);
        return list;
    }

    /** A new recruit joins the party if there's room, otherwise the bench. */
    public String recruit(String name) {
        World.Entry e = World.CATS.get(name);
        int city = Math.max(1, e.city);
        Member m = new Member(name, e.cls, e.trait, World.CITY_MIN_LEVEL[city], World.CITY_WEAPON[city], false);
        if (party.size() < PARTY_SIZE) {
            party.add(m);
            return name + " joined your party!";
        }
        bench.add(m);
        return name + " joined you! (Your party is full, so " + name + " waits on the bench.)";
    }

    public boolean anyoneStanding() {
        for (Member m : party) {
            if (m.hp > 0) {
                return true;
            }
        }
        return false;
    }

    public void healAll() {
        for (Member m : all()) {
            m.fullHeal();
        }
    }
}
