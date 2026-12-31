package rpg.world;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import rpg.party.CatClass;
import rpg.party.Trait;

/** One campaign slot on disk. Stored outside the project and the build output. */
public final class SaveFile {

    private static final Path FILE = Path.of(System.getProperty("user.home"), ".purrvolution", "save.properties");
    private static final String VERSION = "1";

    private SaveFile() {
    }

    public static final class Checkpoint {
        public final PartyData party;
        public final String map;
        public final int x;
        public final int y;

        private Checkpoint(PartyData party, String map, int x, int y) {
            this.party = party;
            this.map = map;
            this.x = x;
            this.y = y;
        }
    }

    public static boolean exists() {
        return Files.exists(FILE);
    }

    public static void clear() throws IOException {
        Files.deleteIfExists(FILE);
    }

    public static void write(PartyData party, String map, int x, int y) throws IOException {
        Properties p = new Properties();
        p.setProperty("version", VERSION);
        p.setProperty("map", map);
        putInt(p, "x", x);
        putInt(p, "y", y);
        putInt(p, "dabloons", party.dabloons);
        putInt(p, "bread", party.bread);
        putInt(p, "expPotions", party.expPotions);
        putInt(p, "expBoostWins", party.expBoostWins);
        p.setProperty("respawn.map", party.respawnMap);
        putInt(p, "respawn.x", party.respawnX);
        putInt(p, "respawn.y", party.respawnY);
        writeMembers(p, "party", party.party);
        writeMembers(p, "bench", party.bench);
        for (String flag : party.flags) {
            p.setProperty("flag." + flag, "true");
        }
        for (Map.Entry<String, Integer> counter : party.counters.entrySet()) {
            putInt(p, "counter." + counter.getKey(), counter.getValue());
        }

        Files.createDirectories(FILE.getParent());
        Path temp = Files.createTempFile(FILE.getParent(), "save-", ".tmp");
        try {
            try (Writer out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                p.store(out, "Purrvolution campaign save");
            }
            try {
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static Checkpoint read() throws IOException {
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            p.load(in);
            if (!VERSION.equals(p.getProperty("version"))) {
                throw new IOException("Unknown save version.");
            }

            String map = required(p, "map");
            int x = number(p, "x");
            int y = number(p, "y");
            GameMap current = mapFor(map);
            if (!current.walkable(x, y)) {
                throw new IOException("Invalid saved position.");
            }

            PartyData party = new PartyData();
            party.dabloons = nonnegative(p, "dabloons");
            party.bread = nonnegative(p, "bread");
            party.expPotions = p.containsKey("expPotions") ? nonnegative(p, "expPotions") : 0;
            // Saves made before EXP Potions have no remaining boost.
            if (p.containsKey("expBoostWins")) {
                party.expBoostWins = nonnegative(p, "expBoostWins");
            }
            party.respawnMap = required(p, "respawn.map");
            party.respawnX = number(p, "respawn.x");
            party.respawnY = number(p, "respawn.y");
            GameMap respawn = map.equals(party.respawnMap) ? current : mapFor(party.respawnMap);
            if (party.respawnX >= 0 && !respawn.walkable(party.respawnX, party.respawnY)) {
                throw new IOException("Invalid respawn position.");
            }
            readMembers(p, "party", party.party, 1, PartyData.PARTY_SIZE);
            readMembers(p, "bench", party.bench, 0, p.size());
            if (party.all().stream().filter(cat -> cat.isPlayer).count() != 1) {
                throw new IOException("Expected one starter cat in the save.");
            }
            for (String key : p.stringPropertyNames()) {
                if (key.startsWith("flag.")) {
                    party.flags.add(key.substring("flag.".length()));
                } else if (key.startsWith("counter.")) {
                    party.counters.put(key.substring("counter.".length()), nonnegative(p, key));
                }
            }
            return new Checkpoint(party, map, x, y);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid save data.", e);
        }
    }

    private static GameMap mapFor(String id) throws IOException {
        if (!id.matches("[a-z0-9_]+") || !Files.isRegularFile(Path.of("assets", "maps", id + ".txt"))) {
            throw new IOException("Saved map is missing.");
        }
        return new GameMap(id);
    }

    private static void writeMembers(Properties p, String group, List<Member> members) {
        putInt(p, group + ".count", members.size());
        for (int i = 0; i < members.size(); i++) {
            String key = group + "." + i + ".";
            Member m = members.get(i);
            p.setProperty(key + "name", m.name);
            p.setProperty(key + "class", m.cls.name());
            p.setProperty(key + "trait", m.trait.name());
            p.setProperty(key + "player", Boolean.toString(m.isPlayer));
            putInt(p, key + "level", m.level);
            putInt(p, key + "exp", m.exp);
            putInt(p, key + "weapon", m.weaponTier);
            putInt(p, key + "hp", m.hp);
            putInt(p, key + "stamina", m.stamina);
        }
    }

    private static void readMembers(Properties p, String group, List<Member> members, int min, int max) {
        int count = number(p, group + ".count");
        if (count < min || count > max) {
            throw new IllegalArgumentException("Invalid member count.");
        }
        for (int i = 0; i < count; i++) {
            String key = group + "." + i + ".";
            int level = number(p, key + "level");
            if (level < 1) {
                throw new IllegalArgumentException("Invalid member level.");
            }
            // Before the starter could move, saves always put them in the first party slot.
            boolean legacyPlayer = group.equals("party") && i == 0;
            boolean player = Boolean.parseBoolean(p.getProperty(key + "player", Boolean.toString(legacyPlayer)));
            Member m = new Member(required(p, key + "name"), CatClass.valueOf(required(p, key + "class")),
                    Trait.valueOf(required(p, key + "trait")), level, nonnegative(p, key + "weapon"), player);
            m.exp = nonnegative(p, key + "exp");
            m.hp = nonnegative(p, key + "hp");
            m.stamina = nonnegative(p, key + "stamina");
            members.add(m);
        }
    }

    private static String required(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing " + key);
        }
        return value;
    }

    private static int number(Properties p, String key) {
        return Integer.parseInt(required(p, key));
    }

    private static int nonnegative(Properties p, String key) {
        int value = number(p, key);
        if (value < 0) {
            throw new IllegalArgumentException("Negative " + key);
        }
        return value;
    }

    private static void putInt(Properties p, String key, int value) {
        p.setProperty(key, Integer.toString(value));
    }
}
