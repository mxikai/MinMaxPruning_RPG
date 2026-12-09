package rpg.world;

import java.awt.Rectangle;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One town or route, loaded from assets/maps/NAME.txt.
 *
 * The file has settings on top, then "---", then the tile grid. One letter
 * = one 16x16 tile:
 *
 *   .  grass          ,  flowers        "  TALL GRASS (encounters)
 *   =  dirt path      :  sand           -  cobblestone
 *   ~  water          b  bridge/dock    T  tree      P  palm tree
 *   D  dead tree      r  rock           ^  cliff     f  fence
 *   _  cave floor     #  cave wall      o  cave mouth (exit)
 *   c  red carpet     w  castle wall    h  wheat (counts as tall grass)
 *   F  fountain       Y  black cat statue
 *
 *   Buildings are rectangles of one capital letter (door = bottom middle):
 *   I  inn    S  shop    B  blacksmith    G  training ground    H  house
 *   K  palace (just for looks: put an exit tile right below its door)
 *
 *   1-9  exits: walk onto one to travel (see "exit N = map M" lines)
 *
 * Settings (any order):
 *   name = Port of Purr
 *   ground = meadow | scrub | sand | cave     (grass colour)
 *   city = 1          (0 on routes; decides prices and levels)
 *   level = 1-4       (levels of wild cats here)
 *   encounters = 10 : Banana Cat, Royal Blade, Royal Mage   (chance % per step)
 *   exit 1 = route1 2          (go to map route1, arrive at its exit 2)
 *   sign X Y = text
 *   chest X Y = dabloons 50    or    chest X Y = bread 1
 *   npc X Y = Name ; talk ; - ; line one | line two
 *   npc X Y = Name ; recruit ; wins 2 ; line one | line two
 *   boss X Y = Warden Barnacle
 *   gate X Y = Royal Shieldguard ; 2   (guard watches exit 2 while it is locked)
 *   start = X Y       (where a new game begins)
 *   intro = line | line            (said the first time you arrive)
 *   lock 2 = boss:Sheriff Scowl + boss:Larry ; message   (exit 2 stays shut
 *                                   until ALL those flags are set)
 *   npc X Y = Name ; ending ; - ; line | line    (talking rolls the credits)
 */
public final class GameMap {

    public static final int TILE = 16;

    public final String id;
    public String name = "?";
    public String ground = "meadow";
    public int city;
    public int minLevel = 1;
    public int maxLevel = 3;
    public int encounterRate;
    public final List<String> encounterNames = new ArrayList<>();
    public int startX = 1;
    public int startY = 1;

    public char[][] tiles;
    public int width;
    public int height;

    public final Map<Character, String[]> exits = new HashMap<>(); // '1' -> {map, exitChar}
    public final Map<Long, String> signs = new HashMap<>();
    public final Map<Long, String> chests = new HashMap<>();
    public final List<Npc> npcs = new ArrayList<>();
    public final List<Building> buildings = new ArrayList<>();
    public final Map<Character, String[]> locks = new HashMap<>(); // '2' -> {flags, message}
    public String[] intro;

    public static final class Npc {
        public final String name;
        public final String kind;   // talk, recruit, boss
        public final String quest;  // "-", "wins 2", "bread 1", "dabloons 50"
        public final String[] lines;
        public final int x;
        public final int y;

        Npc(String name, String kind, String quest, String[] lines, int x, int y) {
            this.name = name;
            this.kind = kind;
            this.quest = quest;
            this.lines = lines;
            this.x = x;
            this.y = y;
        }
    }

    public static final class Building {
        public final char type;
        public final Rectangle r;

        Building(char type, Rectangle r) {
            this.type = type;
            this.r = r;
        }

        public int doorX() {
            return r.x + r.width / 2;
        }

        public int doorY() {
            return r.y + r.height - 1;
        }

        public String label() {
            switch (type) {
                case 'I': return "Inn";
                case 'S': return "Shop";
                case 'B': return "Blacksmith";
                case 'G': return "Training Ground";
                case 'K': return "Palace";
                default: return "House";
            }
        }
    }

    public static long key(int x, int y) {
        return ((long) x << 32) | (y & 0xffffffffL);
    }

    public GameMap(String id) {
        this.id = id;
        List<String> lines;
        try {
            lines = Files.readAllLines(Paths.get("assets/maps/" + id + ".txt"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Couldn't read assets/maps/" + id + ".txt", e);
        }
        int split = lines.indexOf("---");
        for (String raw : lines.subList(0, split)) {
            parseSetting(raw.trim());
        }
        List<String> grid = new ArrayList<>(lines.subList(split + 1, lines.size()));
        while (!grid.isEmpty() && grid.get(grid.size() - 1).trim().isEmpty()) {
            grid.remove(grid.size() - 1);
        }
        height = grid.size();
        width = 0;
        for (String row : grid) {
            width = Math.max(width, row.length());
        }
        tiles = new char[height][width];
        for (int y = 0; y < height; y++) {
            String row = grid.get(y);
            for (int x = 0; x < width; x++) {
                tiles[y][x] = x < row.length() ? row.charAt(x) : 'T';
            }
        }
        findBuildings();
    }

    private void parseSetting(String s) {
        if (s.isEmpty() || s.startsWith("#") || !s.contains("=")) {
            return;
        }
        int eq = s.indexOf('=');
        String left = s.substring(0, eq).trim();
        String value = s.substring(eq + 1).trim();
        String[] l = left.split("\\s+");
        switch (l[0]) {
            case "name": name = value; break;
            case "ground": ground = value; break;
            case "city": city = Integer.parseInt(value); break;
            case "level": {
                String[] r = value.split("-");
                minLevel = Integer.parseInt(r[0].trim());
                maxLevel = Integer.parseInt(r[r.length - 1].trim());
                break;
            }
            case "encounters": {
                String[] parts = value.split(":");
                encounterRate = Integer.parseInt(parts[0].trim());
                for (String n : parts[1].split(",")) {
                    encounterNames.add(n.trim());
                }
                break;
            }
            case "exit": {
                String[] v = value.split("\\s+");
                exits.put(l[1].charAt(0), new String[] {v[0], v[1]});
                break;
            }
            case "sign":
                signs.put(key(Integer.parseInt(l[1]), Integer.parseInt(l[2])), value);
                break;
            case "chest":
                chests.put(key(Integer.parseInt(l[1]), Integer.parseInt(l[2])), value);
                break;
            case "npc": {
                String[] f = value.split(";");
                npcs.add(new Npc(f[0].trim(), f[1].trim(), f[2].trim(), f[3].trim().split("\\s*\\|\\s*"),
                        Integer.parseInt(l[1]), Integer.parseInt(l[2])));
                break;
            }
            case "gate": {
                String[] f = value.split(";", 2);
                npcs.add(new Npc(f[0].trim(), "gate", f[1].trim(), new String[0],
                        Integer.parseInt(l[1]), Integer.parseInt(l[2])));
                break;
            }
            case "boss":
                npcs.add(new Npc(value, "boss", "-", new String[0], Integer.parseInt(l[1]), Integer.parseInt(l[2])));
                break;
            case "intro":
                intro = value.split("\\s*\\|\\s*");
                break;
            case "lock": {
                String[] f = value.split(";", 2);
                locks.put(l[1].charAt(0), new String[] {f[0].trim(), f.length > 1 ? f[1].trim() : "It's locked."});
                break;
            }
            case "start": {
                String[] v = value.split("\\s+");
                startX = Integer.parseInt(v[0]);
                startY = Integer.parseInt(v[1]);
                break;
            }
            default:
                System.out.println("[GameMap] " + id + ": unknown setting '" + l[0] + "'");
        }
    }

    /** Group same-letter capital tiles into building rectangles. */
    private void findBuildings() {
        boolean[][] used = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = tiles[y][x];
                if (used[y][x] || "ISBGHK".indexOf(c) < 0) {
                    continue;
                }
                int w = 0;
                while (x + w < width && tiles[y][x + w] == c && !used[y][x + w]) {
                    w++;
                }
                int h = 0;
                while (y + h < height && tiles[y + h][x] == c) {
                    h++;
                }
                for (int yy = y; yy < y + h; yy++) {
                    for (int xx = x; xx < x + w; xx++) {
                        used[yy][xx] = true;
                    }
                }
                buildings.add(new Building(c, new Rectangle(x, y, w, h)));
            }
        }
    }

    public char at(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return 'T';
        }
        return tiles[y][x];
    }

    public boolean isExit(int x, int y) {
        char c = at(x, y);
        return c >= '1' && c <= '9';
    }

    /** Can you stand here? (NPCs and chests are checked by MapScene.) */
    public boolean walkable(int x, int y) {
        char c = at(x, y);
        return ".,\"=:-b_ch".indexOf(c) >= 0 || isExit(x, y);
    }

    /** Tall grass or wheat: where wild cats hide. */
    public boolean isGrass(int x, int y) {
        char c = at(x, y);
        return c == '"' || c == 'h';
    }

    /** Flags still missing before exit `c` opens (empty = open). */
    public List<String> missingForLock(char c, java.util.Set<String> flags) {
        List<String> missing = new ArrayList<>();
        String[] lock = locks.get(c);
        if (lock != null) {
            for (String f : lock[0].split("\\+")) {
                if (!flags.contains(f.trim())) {
                    missing.add(f.trim());
                }
            }
        }
        return missing;
    }

    public Building buildingAt(int x, int y) {
        for (Building b : buildings) {
            if (b.r.contains(x, y)) {
                return b;
            }
        }
        return null;
    }

    /** Find exit tile `c` (e.g. '2') and return where to stand: one step inside the map. */
    public int[] arrivalFor(char c) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (tiles[y][x] == c) {
                    int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
                    for (int[] d : dirs) {
                        int nx = x + d[0];
                        int ny = y + d[1];
                        if (walkable(nx, ny) && !isExit(nx, ny)) {
                            return new int[] {nx, ny};
                        }
                    }
                    return new int[] {x, y};
                }
            }
        }
        return new int[] {startX, startY};
    }
}
