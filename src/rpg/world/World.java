package rpg.world;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import rpg.party.Cat;
import rpg.party.CatClass;
import rpg.party.Trait;

/**
 * Fixed game data: the seven cities, every cat (assets/data/cats.txt) and
 * every boss (assets/data/bosses.txt). Loaded once at startup.
 */
public final class World {

    private World() {
    }

    // ---- cities (number 1-7, matches "city =" in map files) ---------------

    public static final String[] CITY_NAMES = {
        "-", "Port of Purr", "BatCat Cave", "South Trondia", "Republic of Choco",
        "North Trondia", "Toastland", "CatPital",
    };
    /** Suggested level range per city (design doc 4.1). */
    public static final int[] CITY_MIN_LEVEL = {1, 1, 5, 10, 15, 20, 25, 30};
    public static final int[] CITY_MAX_LEVEL = {5, 5, 10, 15, 20, 25, 30, 35};
    /** Weapon a recruit from this city brings. */
    public static final int[] CITY_WEAPON = {0, 0, 1, 1, 2, 3, 4, 5};

    // ---- cats ---------------------------------------------------------------

    public static final class Entry {
        public final String name;
        public final CatClass cls;
        public final Trait trait;
        public final int city;

        Entry(String name, CatClass cls, Trait trait, int city) {
            this.name = name;
            this.cls = cls;
            this.trait = trait;
            this.city = city;
        }

        public boolean recruitable() {
            return city > 0;
        }
    }

    public static final class Boss {
        public final String name;
        public final CatClass cls;
        public final int level;
        public final EnumSet<CatClass> hunts;
        public final double size;
        public final int depth;
        public final List<String> guardNames = new ArrayList<>();
        public final List<Integer> guardLevels = new ArrayList<>();
        public final String before;
        public final String after;

        Boss(String[] f) {
            name = f[0];
            cls = parseClass(f[1]);
            level = Integer.parseInt(f[2]);
            hunts = EnumSet.noneOf(CatClass.class);
            for (String h : f[3].split("\\+")) {
                hunts.add(parseClass(h));
            }
            size = Double.parseDouble(f[4]);
            depth = Integer.parseInt(f[5]);
            for (String g : f[6].split(",")) {
                String t = g.trim();
                int sp = t.lastIndexOf(' ');
                guardNames.add(t.substring(0, sp));
                guardLevels.add(Integer.parseInt(t.substring(sp + 1)));
            }
            before = f[7];
            after = f[8];
        }

        public Cat toCat() {
            return new Cat(name, cls, Trait.NONE, level, 0, hunts, size);
        }
    }

    public static final Map<String, Entry> CATS = new LinkedHashMap<>();
    public static final Map<String, Boss> BOSSES = new LinkedHashMap<>();

    static {
        for (String[] f : readTable("assets/data/cats.txt")) {
            Trait t = f[2].equals("-") ? Trait.NONE : Trait.valueOf(f[2].toUpperCase());
            CATS.put(f[0], new Entry(f[0], parseClass(f[1]), t, Integer.parseInt(f[3])));
        }
        for (String[] f : readTable("assets/data/bosses.txt")) {
            BOSSES.put(f[0], new Boss(f));
        }
    }

    public static CatClass parseClass(String s) {
        return CatClass.valueOf(s.trim().toUpperCase());
    }

    /** Reads a ";"-separated text file, skipping blank lines and # comments. */
    static List<String[]> readTable(String path) {
        List<String[]> rows = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(Paths.get(path), StandardCharsets.UTF_8)) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) {
                    continue;
                }
                String[] parts = t.split(";");
                for (int i = 0; i < parts.length; i++) {
                    parts[i] = parts[i].trim();
                }
                rows.add(parts);
            }
        } catch (IOException e) {
            System.out.println("[World] Couldn't read " + path + ": " + e.getMessage());
        }
        return rows;
    }

    /** An enemy cat (stray or guard) at a given level. */
    public static Cat enemy(String name, int level) {
        Entry e = CATS.get(name);
        if (e == null) {
            return new Cat(name, CatClass.SWORDSCAT, Trait.NONE, level, 0);
        }
        return new Cat(name, e.cls, e.trait, level, 0);
    }
}
