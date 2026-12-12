package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import rpg.Game;
import rpg.party.Cat;
import rpg.party.CatClass;
import rpg.party.PartyRules;
import rpg.party.PartyState;
import rpg.ui.Art;
import rpg.ui.DialogBox;
import rpg.ui.Sprites;
import rpg.ui.Ui;
import rpg.world.GameMap;
import rpg.world.MapRenderer;
import rpg.world.Member;
import rpg.world.PartyData;
import rpg.world.SaveFile;
import rpg.world.World;

/**
 * Walking around a town or route: tiles, exits, tall grass, NPCs, chests,
 * signs and buildings. Battles start from here and come back here.
 *
 *   Arrows/WASD = walk    Z = talk / open / enter    X = party menu    M = world map    P = title
 */
public class MapScene extends Scene {

    private static final int T = GameMap.TILE;
    private static final int STEP_SPEED = 2; // pixels per frame (16 px = 8 frames per tile)

    private final GameMap map;
    private final BufferedImage mapImage;
    private final PartyData save;
    private final DialogBox dialog = new DialogBox();
    private final Random rng = new Random();

    private int tx;          // tile the player stands on (or is leaving)
    private int ty;
    private int dirX;        // direction of the current step
    private int dirY;
    private int moved;       // pixels moved in the current step (0 = standing)
    private int faceX = 0;
    private int faceY = 1;
    private boolean faceLeft;
    private String intro;    // shown once when the scene starts

    public MapScene(Game game, String mapId, int x, int y) {
        super(game);
        this.map = new GameMap(mapId);
        this.mapImage = MapRenderer.render(map);
        this.save = game.save;
        if (x < 0) {
            x = map.startX;
            y = map.startY;
        }
        this.tx = x;
        this.ty = y;
    }

    /** Arrive through exit `exitChar` of map `mapId`. */
    public static MapScene arriveAt(Game game, String mapId, char exitChar) {
        GameMap m = new GameMap(mapId);
        int[] p = m.arrivalFor(exitChar);
        return new MapScene(game, mapId, p[0], p[1]);
    }

    /** Show these lines as soon as the map appears. */
    public MapScene withIntro(String text) {
        this.intro = text;
        return this;
    }

    @Override
    public void enter() {
        List<String> lines = new ArrayList<>();
        if (intro != null) {
            for (String l : intro.split("\n")) {
                lines.add(l);
            }
            intro = null;
        }
        // the first time you ever arrive here, the map can say something
        if (map.intro != null && save.flags.add("visited:" + map.id)) {
            for (String l : map.intro) {
                lines.add(l);
            }
        }
        if (!lines.isEmpty()) {
            dialog.say(lines.toArray(new String[0]));
        }
    }

    // ------------------------------------------------------------------
    // What's where
    // ------------------------------------------------------------------

    private boolean npcVisible(GameMap.Npc n) {
        if (n.kind.equals("boss")) {
            return !save.flags.contains("boss:" + n.name);
        }
        if (n.kind.equals("gate")) {
            return !map.missingForLock(n.quest.charAt(0), save.flags).isEmpty();
        }
        if (n.kind.equals("recruit")) {
            return !save.owns(n.name);
        }
        return true;
    }

    private GameMap.Npc npcAt(int x, int y) {
        for (GameMap.Npc n : map.npcs) {
            if (n.x == x && n.y == y && npcVisible(n)) {
                return n;
            }
        }
        return null;
    }

    private boolean blockedTile(int x, int y) {
        long k = GameMap.key(x, y);
        return !map.walkable(x, y) || map.signs.containsKey(k) || map.chests.containsKey(k);
    }

    private String chestFlag(int x, int y) {
        return "chest:" + map.id + ":" + x + ":" + y;
    }

    // ------------------------------------------------------------------
    // Update + input
    // ------------------------------------------------------------------

    @Override
    public void update() {
        super.update();
        if (dialog.isOpen()) {
            dialog.update();
            return;
        }
        if (moved > 0) {
            moved += STEP_SPEED;
            if (moved >= T) {
                moved = 0;
                tx += dirX;
                ty += dirY;
                onStep();
            }
            return;
        }
        int dx = 0;
        int dy = 0;
        if (game.isHeld(KeyEvent.VK_LEFT) || game.isHeld(KeyEvent.VK_A)) {
            dx = -1;
        } else if (game.isHeld(KeyEvent.VK_RIGHT) || game.isHeld(KeyEvent.VK_D)) {
            dx = 1;
        } else if (game.isHeld(KeyEvent.VK_UP) || game.isHeld(KeyEvent.VK_W)) {
            dy = -1;
        } else if (game.isHeld(KeyEvent.VK_DOWN) || game.isHeld(KeyEvent.VK_S)) {
            dy = 1;
        }
        if (dx != 0 || dy != 0) {
            faceX = dx;
            faceY = dy;
            if (dx != 0) {
                faceLeft = dx < 0;
            }
            int nextX = tx + dx;
            int nextY = ty + dy;
            GameMap.Npc npc = npcAt(nextX, nextY);
            if (npc != null && npc.kind.equals("gate")) {
                talkTo(npc);
            } else if (npc == null && !blockedTile(nextX, nextY)) {
                dirX = dx;
                dirY = dy;
                moved = STEP_SPEED;
            }
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (dialog.isOpen()) {
            dialog.keyPressed(e);
            return;
        }
        if (moved > 0) {
            return;
        }
        if (isConfirm(e)) {
            interact(tx + faceX, ty + faceY);
        } else if (e.getKeyCode() == KeyEvent.VK_X || e.getKeyCode() == KeyEvent.VK_ESCAPE) {
            game.setScene(new PartyMenuScene(game, this));
        } else if (e.getKeyCode() == KeyEvent.VK_M) {
            game.setScene(new WorldMapScene(game, this, map.name));
        } else if (e.getKeyCode() == KeyEvent.VK_P) {
            game.setScene(new TitleScene(game, this));
        }
    }

    /** Called every time the player finishes a step onto a new tile. */
    private void onStep() {
        if (map.isExit(tx, ty)) {
            char exitChar = map.at(tx, ty);
            if (!map.missingForLock(exitChar, save.flags).isEmpty()) {
                tx -= dirX; // still locked: step back
                ty -= dirY;
                dialog.say("* " + map.locks.get(exitChar)[1]);
                return;
            }
            String[] ex = map.exits.get(exitChar);
            if (ex == null || !new java.io.File("assets/maps/" + ex[0] + ".txt").exists()) {
                // that map isn't built yet: step back
                tx -= dirX;
                ty -= dirY;
                dialog.say("* This way isn't open yet. (Coming in the next update!)");
                return;
            }
            game.setScene(arriveAt(game, ex[0], ex[1].charAt(0)));
            return;
        }
        if (map.isGrass(tx, ty) && map.encounterRate > 0 && rng.nextInt(100) < map.encounterRate) {
            wildBattle();
        }
    }

    // ------------------------------------------------------------------
    // Talking, reading, opening
    // ------------------------------------------------------------------

    private void interact(int x, int y) {
        long k = GameMap.key(x, y);
        GameMap.Npc npc = npcAt(x, y);
        if (npc != null) {
            talkTo(npc);
            return;
        }
        if (map.signs.containsKey(k)) {
            dialog.say("* " + map.signs.get(k));
            return;
        }
        if (map.chests.containsKey(k)) {
            openChest(x, y, map.chests.get(k));
            return;
        }
        GameMap.Building b = entranceAt(x, y);
        if (b != null) {
            Buildings.enter(this, b);
        }
    }

    private GameMap.Building entranceAt(int x, int y) {
        GameMap.Building b = map.buildingAt(x, y);
        return b != null && faceY == -1 && x == b.doorX() && y == b.doorY() ? b : null;
    }

    private void openChest(int x, int y, String contents) {
        String flag = chestFlag(x, y);
        if (save.flags.contains(flag)) {
            dialog.say("* The chest is empty.");
            return;
        }
        save.flags.add(flag);
        String[] p = contents.split("\\s+");
        int n = Integer.parseInt(p[1]);
        if (p[0].equals("bread")) {
            save.bread += n;
            dialog.say("* You found " + n + " Bread! (Bread: " + save.bread + ")");
        } else {
            save.dabloons += n;
            dialog.say("* You found " + n + " Dabloons! (Dabloons: " + save.dabloons + ")");
        }
    }

    private void talkTo(GameMap.Npc n) {
        if (n.kind.equals("gate")) {
            dialog.say(n.name + ": " + map.locks.get(n.quest.charAt(0))[1]);
            return;
        }
        if (n.kind.equals("boss")) {
            World.Boss boss = World.BOSSES.get(n.name);
            String warning = "* " + boss.name + " (Lv. " + boss.level + ")";
            if (!boss.guardLevels.isEmpty()) {
                int low = java.util.Collections.min(boss.guardLevels);
                int high = java.util.Collections.max(boss.guardLevels);
                String levels = low == high ? "" + low : low + "-" + high;
                warning += " | Guards: " + boss.guardLevels.size() + " (Lv. " + levels + ")";
            }
            dialog.say(n.name + ": " + boss.before, warning)
                    .ask(1, c -> {
                        if (c == 0) {
                            bossBattle(boss);
                        }
                    }, "Fight!", "Not yet");
            return;
        }
        if (n.kind.equals("recruit")) {
            talkToRecruit(n);
            return;
        }
        if (n.kind.equals("ending")) {
            String[] lines = new String[n.lines.length];
            for (int i = 0; i < lines.length; i++) {
                lines[i] = n.name + ": " + n.lines[i];
            }
            dialog.say(lines).ask(c -> {
                if (c == 0) {
                    game.setScene(new CreditsScene(game, this));
                }
            }, "The End", "Keep walking");
            return;
        }
        String[] lines = new String[n.lines.length];
        for (int i = 0; i < lines.length; i++) {
            lines[i] = n.name + ": " + n.lines[i];
        }
        dialog.say(lines);
    }

    /**
     * Sidequest recruits. Quest types:
     *   wins N      - win N battles after talking to them
     *   bread N     - give them N Bread
     *   dabloons N  - pay N Dabloons
     *   boss NAME   - defeat that boss
     *   -           - joins right away
     */
    private void talkToRecruit(GameMap.Npc n) {
        String[] q = n.quest.split("\\s+", 2);
        String type = q[0];
        String arg = q.length > 1 ? q[1] : "";
        String ask = n.name + ": " + n.lines[0];
        String request = n.lines.length > 1 ? n.name + ": " + n.lines[1] : "";
        String thanks = n.lines.length > 2 ? n.name + ": " + n.lines[2] : n.name + ": Let's go!";
        String counter = "wins:" + n.name;

        Runnable join = () -> {
            String msg = save.recruit(n.name);
            dialog.say(thanks, "* " + msg);
        };

        switch (type) {
            case "wins": {
                int need = Integer.parseInt(arg);
                if (!save.counters.containsKey(counter)) {
                    save.counters.put(counter, 0);
                    dialog.say(ask, request);
                } else if (save.counters.get(counter) >= need) {
                    join.run();
                } else {
                    dialog.say(n.name + ": " + save.counters.get(counter) + " of " + need + " wins so far. Keep going!");
                }
                break;
            }
            case "bread": {
                int need = Integer.parseInt(arg);
                dialog.say(ask, request).ask(c -> {
                    if (c == 0 && save.bread >= need) {
                        save.bread -= need;
                        join.run();
                    } else if (c == 0) {
                        dialog.say("* You don't have enough Bread. (The shop sells it.)");
                    }
                }, "Give " + need + " Bread", "Not now");
                break;
            }
            case "dabloons": {
                int need = Integer.parseInt(arg);
                dialog.say(ask, request).ask(c -> {
                    if (c == 0 && save.dabloons >= need) {
                        save.dabloons -= need;
                        join.run();
                    } else if (c == 0) {
                        dialog.say("* You only have " + save.dabloons + " Dabloons.");
                    }
                }, "Pay " + need + " Dabloons", "Not now");
                break;
            }
            case "boss":
                if (save.flags.contains("boss:" + arg)) {
                    join.run();
                } else {
                    dialog.say(ask, request);
                }
                break;
            default:
                join.run();
        }
    }

    // ------------------------------------------------------------------
    // Battles
    // ------------------------------------------------------------------

    private enum BattleKind { WILD, BOSS, SPARRING }

    private void wildBattle() {
        List<Cat> enemies = new ArrayList<>();
        List<String> pool = new ArrayList<>();
        for (String name : map.encounterNames) {
            if (!save.owns(name)) {
                pool.add(name);
            }
        }
        if (pool.isEmpty()) {
            return;
        }
        int size = 1 + rng.nextInt(Math.min(3, save.party.size()));
        for (int i = 0; i < size; i++) {
            String name = pool.get(rng.nextInt(pool.size()));
            int level = map.minLevel + rng.nextInt(map.maxLevel - map.minLevel + 1);
            enemies.add(World.enemy(name, level));
        }
        String who = size == 1 ? "A wild " + enemies.get(0).name + " jumps"
                : size + " cats jump";
        startBattle(enemies, 3, BattleKind.WILD, "* " + who + " out of the tall grass!", null);
    }

    private void bossBattle(World.Boss boss) {
        List<Cat> enemies = new ArrayList<>();
        enemies.add(boss.toCat());
        for (int i = 0; i < boss.guardNames.size(); i++) {
            enemies.add(World.enemy(boss.guardNames.get(i), boss.guardLevels.get(i)));
        }
        startBattle(enemies, boss.depth, BattleKind.BOSS,
                "* " + boss.name + " attacks with " + boss.guardNames.size() + " royal guards!",
                () -> {
                    save.flags.add("boss:" + boss.name);
                    return boss.name + ": " + boss.after;
                });
    }

    /** Something to run after winning that returns an extra line of text. */
    private interface WinExtra {
        String run();
    }

    void startSparring(List<Cat> partners) {
        startBattle(partners, 3, BattleKind.SPARRING, "* Sparring practice! (No one really gets hurt here.)", null);
    }

    /** Start a battle with the party's current HP and Bread. */
    private void startBattle(List<Cat> enemies, int depth, BattleKind kind, String text, WinExtra extra) {
        boolean sparring = kind == BattleKind.SPARRING;
        boolean canFlee = kind != BattleKind.BOSS;
        List<Member> party = save.party;
        Cat[] players = new Cat[party.size()];
        int[] hp = new int[party.size() + enemies.size()];
        for (int i = 0; i < party.size(); i++) {
            players[i] = party.get(i).toCat();
            hp[i] = Math.min(party.get(i).hp, players[i].maxHp);
        }
        Cat[] foes = enemies.toArray(new Cat[0]);
        for (int i = 0; i < foes.length; i++) {
            hp[party.size() + i] = foes[i].maxHp;
        }
        PartyRules rules = new PartyRules(players, foes, sparring ? 0.75 : 1.0);
        if (!rules.sideAlive(rules.start(hp, 0), PartyRules.PLAYER)) {
            dialog.say("* Everyone in your party is knocked out! Rest at an inn first.");
            return;
        }
        final int[] hpBefore = new int[party.size()];
        for (int i = 0; i < party.size(); i++) {
            hpBefore[i] = party.get(i).hp;
        }
        PartyBattleScene battle = new PartyBattleScene(game, rules, rules.start(hp, save.bread),
                depth, canFlee, text);
        battle.onWin = () -> afterWin(battle, rules, extra, kind, hpBefore);
        battle.onFlee = () -> {
            syncHp(battle.state(), sparring, hpBefore);
            game.setScene(this);
        };
        battle.onLose = () -> {
            if (sparring) {
                syncHp(battle.state(), true, hpBefore);
                int avgLevel = (int) enemies.stream().mapToInt(foe -> foe.level).average().orElse(1);
                int exp = sparringExp(avgLevel) / 2;
                List<String> lines = new ArrayList<>();
                lines.add("* You lost the match but earned " + exp + " practice EXP per eligible cat.");
                awardBattleExp(exp, true, lines);
                game.setScene(this);
                dialog.say(lines.toArray(new String[0]));
            } else {
                wipeOut();
            }
        };
        if (kind == BattleKind.WILD) {
            game.setScene(new WildEncounterScene(game, this, battle));
        } else {
            game.setScene(battle);
        }
    }

    /** Copy HP and Bread back from the battle. Sparring never really hurts. */
    private void syncHp(PartyState s, boolean sparring, int[] hpBefore) {
        for (int i = 0; i < save.party.size(); i++) {
            save.party.get(i).hp = sparring ? hpBefore[i] : s.hp[i];
        }
        if (!sparring) {
            save.bread = s.items;
        }
    }

    private void afterWin(PartyBattleScene battle, PartyRules rules, WinExtra extra, BattleKind kind,
                          int[] hpBefore) {
        boolean sparring = kind == BattleKind.SPARRING;
        boolean boss = kind == BattleKind.BOSS;
        PartyState s = battle.state();
        syncHp(s, sparring, hpBefore);
        List<String> lines = new ArrayList<>();

        // EXP and Dabloons (design doc 7.7)
        int totalLevel = 0;
        int foes = 0;
        for (int i = rules.numPlayers; i < rules.cats.length; i++) {
            totalLevel += rules.cats[i].level;
            foes++;
        }
        int avgLevel = Math.max(1, totalLevel / foes);
        int exp = sparring ? sparringExp(avgLevel) : boss ? 150 * avgLevel : 40 * avgLevel;
        if (kind == BattleKind.WILD && save.expBoostWins > 0) {
            exp += exp / 2;
            save.expBoostWins--;
            lines.add("* EXP Potion: +50% EXP (" + save.expBoostWins + " boosted wins left).");
        }

        awardBattleExp(exp, sparring, lines);

        lines.add(0, "* Your party earned " + exp + " EXP each." + (save.bench.isEmpty() ? "" : " (Bench: half.)"));
        if (!sparring) {
            int coins = (boss ? 50 : 7) * totalLevel;
            if (boss && "Foreman Fang".equals(rules.cats[rules.numPlayers].name)) {
                coins = 1500;
            }
            save.dabloons += coins;
            lines.add(1, "* You found " + coins + " Dabloons!");
            for (String key : new ArrayList<>(save.counters.keySet())) {
                if (key.startsWith("wins:")) {
                    save.counters.put(key, save.counters.get(key) + 1);
                }
            }
        }

        // spared strays who want to join
        for (int i : battle.spared) {
            String name = rules.cats[i].name;
            World.Entry e = World.CATS.get(name);
            if (e != null && e.recruitable() && !save.owns(name)) {
                lines.add("* " + name + " follows you out of the grass...");
                lines.add("* " + save.recruit(name));
            }
        }
        if (extra != null) {
            lines.add(0, extra.run());
        }
        game.setScene(this);
        dialog.say(lines.toArray(new String[0]));
        if (save.flags.contains("boss:Larry") && save.flags.add("ending")) {
            dialog.then(this::finale);
        }
    }

    private static int sparringExp(int avgLevel) {
        return 25 * avgLevel;
    }

    private void awardBattleExp(int exp, boolean sparring, List<String> lines) {
        int cap = World.CITY_MAX_LEVEL[Math.max(1, map.city)];
        for (Member m : save.party) {
            if (m.hp > 0 && !(sparring && m.level >= cap)) {
                int ups = m.gainExp(exp);
                if (ups > 0) {
                    lines.add("* " + displayName(m) + " grew to level " + m.level + "!");
                }
            }
            if (sparring) {
                m.stamina = Math.max(0, m.stamina - 5);
            }
        }
        for (Member m : save.bench) {
            if (!(sparring && m.level >= cap)) {
                m.gainExp(exp / 2);
            }
        }
    }

    /** Larry is beaten: the kingdom is free. Back to where it all started. */
    private void finale() {
        save.healAll();
        save.respawnMap = "port_of_purr_free";
        save.respawnX = -1;
        String me = save.player().name;
        MapScene home = new MapScene(game, "port_of_purr_free", -1, -1);
        home.withIntro("* Larry's crown rolls across the throne room floor and stops at your feet.\n"
                + "* The royal guards look at each other... and drop their spears.\n"
                + "* Word spreads from CatPital to every town: the tyrant is gone.\n"
                + "* The cats of the North and the South choose a new ruler. They choose " + me + ".\n"
                + "* One season later...\n"
                + "* " + me + " comes home to Port of Purr.");
        game.setScene(home);
    }

    /** Everyone fainted: wake up at the last inn, lose half your Dabloons. */
    private void wipeOut() {
        int lost = save.dabloons / 2;
        save.dabloons -= lost;
        save.healAll();
        MapScene home = new MapScene(game, save.respawnMap, save.respawnX, save.respawnY);
        home.withIntro("* ...You wake up at the inn, fully rested.\n* You dropped " + lost
                + " Dabloons while you were out cold.");
        game.setScene(home);
    }

    // ------------------------------------------------------------------
    // Used by Buildings
    // ------------------------------------------------------------------

    public DialogBox dialog() {
        return dialog;
    }

    void writeCheckpoint() throws IOException {
        SaveFile.write(save, map.id, tx, ty);
    }

    public PartyData save() {
        return save;
    }

    public GameMap map() {
        return map;
    }

    /** Remember the tile in front of this door as the place to wake up after losing. */
    public void setRespawnHere() {
        save.respawnMap = map.id;
        save.respawnX = tx;
        save.respawnY = ty;
    }

    public static String displayName(Member m) {
        return m.name;
    }

    // ------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------

    @Override
    public void draw(Graphics2D g) {
        drawWorld(g);
        drawHud(g);
        dialog.draw(g);
    }

    void drawWorld(Graphics2D g) {
        int playerPx = tx * T + dirX * moved;
        int playerPy = ty * T + dirY * moved;
        int mapW = map.width * T;
        int mapH = map.height * T;
        int camX = mapW <= Game.WIDTH ? (mapW - Game.WIDTH) / 2
                : Math.max(0, Math.min(mapW - Game.WIDTH, playerPx + T / 2 - Game.WIDTH / 2));
        int camY = mapH <= Game.HEIGHT ? (mapH - Game.HEIGHT) / 2
                : Math.max(0, Math.min(mapH - Game.HEIGHT, playerPy + T / 2 - Game.HEIGHT / 2));

        g.setColor(Color.BLACK);
        g.fillRect(0, 0, Game.WIDTH, Game.HEIGHT);
        g.drawImage(mapImage, -camX, -camY, null);

        // signs and chests
        for (long k : map.signs.keySet()) {
            drawSign(g, (int) (k >> 32) * T - camX, (int) k * T - camY);
        }
        for (long k : map.chests.keySet()) {
            int x = (int) (k >> 32);
            int y = (int) k;
            drawChest(g, x * T - camX, y * T - camY, save.flags.contains(chestFlag(x, y)));
        }

        // NPCs and the player, back to front
        List<int[]> order = new ArrayList<>();
        for (int i = 0; i < map.npcs.size(); i++) {
            if (npcVisible(map.npcs.get(i))) {
                order.add(new int[] {map.npcs.get(i).y * T, i});
            }
        }
        order.add(new int[] {playerPy, -1});
        order.sort((a, b) -> Integer.compare(a[0], b[0]));
        for (int[] o : order) {
            if (o[1] < 0) {
                int bob = moved > 0 && (moved / 4) % 2 == 0 ? 1 : 0;
                Member lead = save.leader(); // fallen cats don't walk
                drawWalker(g, lead.spriteName(), playerPx - camX + T / 2, playerPy - camY + T - bob,
                        faceLeft, lead.cls);
            } else {
                GameMap.Npc n = map.npcs.get(o[1]);
                boolean boss = n.kind.equals("boss");
                drawWalker(g, n.name, n.x * T - camX + T / 2, n.y * T - camY + T, false, null);
                if (boss) { // a red "!" drawn as pixels (text would show through menus)
                    int ex = n.x * T - camX + 7;
                    int ey = n.y * T - camY - 16 + (ticks / 15) % 2;
                    g.setColor(Ui.RED);
                    g.fillRect(ex, ey, 2, 6);
                    g.fillRect(ex, ey + 8, 2, 2);
                }
            }
        }
    }

    /** Overworld characters are your 40px sprites at half size (20px). */
    private void drawWalker(Graphics2D g, String sprite, int cx, int bottom, boolean flip, CatClass cls) {
        BufferedImage img = Sprites.get(sprite);
        if (img == null) {
            Art.cat(g, sprite, cls == null ? CatClass.SWORDSCAT : cls, cx, bottom, 1);
            return;
        }
        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(cx - 7, bottom - 3, 14, 4);
        int w = img.getWidth() / 2;
        int h = img.getHeight() / 2;
        if (flip) {
            g.drawImage(img, cx + w / 2, bottom - h, -w, h, null);
        } else {
            g.drawImage(img, cx - w / 2, bottom - h, w, h, null);
        }
    }

    private void drawSign(Graphics2D g, int x, int y) {
        g.setColor(new Color(36, 28, 44));
        g.fillRect(x + 2, y + 2, 12, 9);
        g.setColor(new Color(226, 196, 140));
        g.fillRect(x + 3, y + 3, 10, 7);
        g.setColor(new Color(150, 112, 70));
        g.fillRect(x + 4, y + 5, 8, 1);
        g.fillRect(x + 4, y + 7, 6, 1);
        g.setColor(new Color(110, 74, 50));
        g.fillRect(x + 7, y + 11, 2, 5);
    }

    private void drawChest(Graphics2D g, int x, int y, boolean open) {
        g.setColor(new Color(36, 28, 44));
        g.fillRect(x + 2, y + 4, 12, 10);
        g.setColor(open ? new Color(120, 74, 40) : new Color(196, 122, 58));
        g.fillRect(x + 3, y + 5, 10, 8);
        g.setColor(new Color(150, 88, 44));
        g.fillRect(x + 3, y + 9, 10, 4);
        if (!open) {
            g.setColor(new Color(250, 210, 70));
            g.fillRect(x + 7, y + 8, 2, 3);
        }
    }

    private void drawHud(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, Game.WIDTH, 12);
        Ui.text(g, map.name, 4, 2, Ui.SMALL, Color.WHITE);
        String right = save.dabloons + " Dabloons   Bread x" + save.bread;
        Ui.text(g, right, 316 - Ui.width(g, right, Ui.SMALL), 2, Ui.SMALL, Ui.YELLOW);
        if (!dialog.isOpen()) {
            GameMap.Building entrance = entranceAt(tx + faceX, ty + faceY);
            String action = entrance == null ? "Z talk" : "Z enter " + entrance.label();
            Ui.text(g, action + "   X party   M map   P title", 4, 230, Ui.SMALL,
                    new Color(255, 255, 255, 150));
            if (save.expBoostWins > 0) {
                String boost = "EXP +50% (" + save.expBoostWins + ")";
                Ui.text(g, boost, 316 - Ui.width(g, boost, Ui.SMALL), 230, Ui.SMALL, Ui.YELLOW);
            }
        }
    }
}
