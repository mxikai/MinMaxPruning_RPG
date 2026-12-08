package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import rpg.Game;
import rpg.party.Action;
import rpg.party.Cat;
import rpg.party.CatClass;
import rpg.party.PartyAlphaBeta;
import rpg.party.PartyBenchmark;
import rpg.party.PartyMinimax;
import rpg.party.PartyResult;
import rpg.party.PartyRules;
import rpg.party.PartyState;
import rpg.party.Trait;
import rpg.ui.Art;
import rpg.ui.Sprites;
import rpg.ui.Typewriter;
import rpg.ui.Ui;

/**
 * Undertale-style PARTY battle: your 4 cats vs up to 4 enemies.
 *
 * Turn order comes from PartyRules (fastest cat first). On your cat's turn
 * you pick FIGHT / ACT / ITEM / MERCY and a target. On an enemy's turn the
 * enemy runs alpha-beta on the current PartyState and plays its move. Plain
 * minimax runs on the same state in the background, only so we can show
 * both node counts on screen.
 */
public class PartyBattleScene extends Scene {

    private enum Phase { TEXT, MENU, SUBMENU, TARGET, FIGHT_BAR }

    /** What the target we're about to pick is for. */
    private enum Pending { FIGHT, SKILL, ITEM, CHECK, SPARE }

    private static final String[] BUTTONS = {"FIGHT", "ACT", "ITEM", "MERCY"};

    private final PartyRules rules;
    private final int enemyDepth;
    private final boolean canFlee;
    private final String intro;
    private final PartyAlphaBeta alphaBeta;
    private final Random rng = new Random();
    private PartyState state;

    /** What happens after the battle. Step 4 will set these from the map. */
    public Runnable onWin;
    public Runnable onLose;
    public Runnable onFlee;

    private Phase phase = Phase.TEXT;
    private final Typewriter tw = new Typewriter();
    private Runnable afterText;

    private int button;
    private String[] subOptions;
    private int subSelected;
    private Pending pending;
    private List<Integer> targets = new ArrayList<>();
    private int targetSel;

    // timing bar
    private static final int BAR_X = 14;
    private static final int BAR_W = 184;
    private double barPos;

    // effects
    private final int[] hitTimer;
    private final String[] popup;
    private final Color[] popupColor;
    private final int[] popTimer;

    // the action name shown on the top strip (like old Final Fantasy)
    private String banner = "";
    private int bannerTimer;

    // AI stats for the on-screen line
    private boolean showAiLine;
    private PartyResult lastAlphaBeta;
    private volatile PartyResult lastMinimax;
    private volatile int aiTurnId;

    /** Enemies you spared with MERCY (indices into rules.cats). */
    public final List<Integer> spared = new ArrayList<>();

    public PartyBattleScene(Game game, PartyRules rules, int items, int enemyDepth,
                            boolean canFlee, String intro) {
        this(game, rules, rules.start(items), enemyDepth, canFlee, intro);
    }

    /** Start from a given state (e.g. your party's current HP). */
    public PartyBattleScene(Game game, PartyRules rules, PartyState start, int enemyDepth,
                            boolean canFlee, String intro) {
        super(game);
        this.rules = rules;
        this.enemyDepth = enemyDepth;
        this.canFlee = canFlee;
        this.intro = intro;
        this.alphaBeta = new PartyAlphaBeta(rules);
        this.state = start;
        int n = rules.cats.length;
        hitTimer = new int[n];
        popup = new String[n];
        popupColor = new Color[n];
        popTimer = new int[n];
        onWin = () -> game.setScene(new TitleScene(game));
        onLose = () -> game.setScene(new GameOverScene(game));
        onFlee = () -> game.setScene(new TitleScene(game));
    }

    @Override
    public void enter() {
        show(intro, this::nextTurn);
    }

    // ------------------------------------------------------------------
    // Flow
    // ------------------------------------------------------------------

    private void show(String message, Runnable next) {
        phase = Phase.TEXT;
        tw.set(message);
        afterText = next;
    }

    private int actor() {
        return rules.actor(state);
    }

    private boolean isEnemy(int i) {
        return rules.side(i) == PartyRules.ENEMY;
    }

    /** Whose turn is it? Ask the player, or let the AI move. */
    private void nextTurn() {
        showAiLine = false;
        if (!rules.sideAlive(state, PartyRules.ENEMY)) {
            show("* You won the battle!", onWin);
            return;
        }
        if (!rules.sideAlive(state, PartyRules.PLAYER)) {
            show("* Your whole party was knocked out...", onLose);
            return;
        }
        if (isEnemy(actor())) {
            enemyTurn();
        } else {
            toMenu();
        }
    }

    private void toMenu() {
        phase = Phase.MENU;
        Cat c = rules.cats[actor()];
        tw.set("* What will " + c.name + " do?");
    }

    // ------------------------------------------------------------------
    // Enemy turn: THE AI
    // ------------------------------------------------------------------

    private void enemyTurn() {
        lastAlphaBeta = alphaBeta.chooseAction(state, enemyDepth);
        runMinimaxInBackground(state);
        Action a = lastAlphaBeta.action;
        double roll = 0.85 + 0.3 * rng.nextDouble();
        play(a, roll, rollDodge(a));
        showAiLine = true;
    }

    /** Plain minimax on the same state, only to show its node count. */
    private void runMinimaxInBackground(PartyState snapshot) {
        final int id = ++aiTurnId;
        lastMinimax = null;
        Thread t = new Thread(() -> {
            PartyResult mm = new PartyMinimax(rules).chooseAction(snapshot, enemyDepth);
            if (id == aiTurnId) {
                lastMinimax = mm;
            }
        });
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------------
    // Playing an action (both sides)
    // ------------------------------------------------------------------

    private boolean rollDodge(Action a) {
        return a.target >= 0 && rules.cats[a.target].trait == Trait.LUCKY
                && (a.type == Action.Type.ATTACK || a.type == Action.Type.SKILL || a.type.larryName != null)
                && isEnemy(a.target) != isEnemy(actor())
                && rng.nextDouble() < Trait.DODGE_CHANCE;
    }

    private void play(Action a, double roll, boolean dodged) {
        int me = actor();
        PartyState before = state;
        state = rules.apply(state, a, roll, dodged);
        String msg = "* " + PartyBenchmark.describe(rules, before, state, me, a);
        banner = actionName(me, a);
        bannerTimer = 90;
        if (dodged) {
            msg = "* " + rules.cats[a.target].name + " dodged " + rules.cats[me].name + "'s attack! (Lucky)";
            if (a.type == Action.Type.ROYAL_PARRY) {
                msg += " Larry braces!";
            }
        }
        for (int i = 0; i < rules.cats.length; i++) {
            int diff = state.hp[i] - before.hp[i];
            if (diff < 0) {
                hitTimer[i] = 24;
                pop(i, "-" + (-diff), Ui.RED);
            } else if (diff > 0) {
                pop(i, "+" + diff, Ui.GREEN);
            }
        }
        if (dodged) {
            pop(a.target, "MISS", Ui.GREY);
        }
        show(msg, this::nextTurn);
    }

    /** The battle's current state (HP left, items left) for after the fight. */
    public PartyState state() {
        return state;
    }

    /** Short name of a move for the top banner. */
    private String actionName(int me, Action a) {
        Cat c = rules.cats[me];
        if (a.type.larryName != null) {
            return c.name + ": " + a.type.larryName;
        }
        switch (a.type) {
            case SKILL: return c.name + ": " + c.cls.skill;
            case DEFEND: return c.name + ": Defend";
            case ITEM: return c.name + ": Bread";
            default: return c.name + ": Attack";
        }
    }

    private void pop(int i, String text, Color color) {
        popup[i] = text;
        popupColor[i] = color;
        popTimer[i] = 50;
    }

    // ------------------------------------------------------------------
    // Player menus
    // ------------------------------------------------------------------

    /** Targets of the given type that the rules allow right now. */
    private List<Integer> legalTargets(Action.Type type) {
        List<Integer> list = new ArrayList<>();
        for (Action a : rules.legalActions(state)) {
            if (a.type == type && a.target >= 0 && !list.contains(a.target)) {
                list.add(a.target);
            }
        }
        list.sort(null); // left to right on screen
        return list;
    }

    private void chooseButton() {
        Cat c = rules.cats[actor()];
        switch (button) {
            case 0: // FIGHT
                pickTarget(Pending.FIGHT, legalTargets(Action.Type.ATTACK));
                break;
            case 1: // ACT
                openSub(c.cls.skill, "Defend", "Check");
                break;
            case 2: // ITEM
                if (state.items <= 0) {
                    show("* You don't have any Bread left.", this::toMenu);
                } else {
                    openSub("Bread x" + state.items + "  (+40% HP)");
                }
                break;
            default: // MERCY
                openSub("Spare", "Flee");
        }
    }

    private void openSub(String... options) {
        subOptions = options;
        subSelected = 0;
        phase = Phase.SUBMENU;
    }

    private void chooseSub() {
        int me = actor();
        Cat c = rules.cats[me];
        if (button == 1) {                                  // ACT
            if (subSelected == 0) {
                if (c.cls == CatClass.HEALER && state.isLarryHexed(me)) {
                    show("* Curfew Curse has sealed Heal for this turn.", this::toMenu);
                    return;
                }
                if (c.cls == CatClass.TANK) {
                    if (state.taunter[PartyRules.PLAYER] == me) {
                        show("* " + c.name + " is already taunting.", this::toMenu);
                    } else {
                        play(new Action(Action.Type.SKILL, me), 1.0, false);
                    }
                } else {
                    List<Integer> t = legalTargets(Action.Type.SKILL);
                    if (t.isEmpty()) {
                        show("* Everyone is already at full HP.", this::toMenu);
                    } else {
                        pickTarget(Pending.SKILL, t);
                    }
                }
            } else if (subSelected == 1) {
                play(new Action(Action.Type.DEFEND, -1), 1.0, false);
            } else {
                pickTarget(Pending.CHECK, livingEnemies());
            }
        } else if (button == 2) {                           // ITEM
            List<Integer> t = legalTargets(Action.Type.ITEM);
            if (t.isEmpty()) {
                show("* Everyone is already at full HP.", this::toMenu);
            } else {
                pickTarget(Pending.ITEM, t);
            }
        } else if (subSelected == 0) {                      // MERCY > Spare
            List<Integer> weak = new ArrayList<>();
            for (int i : livingEnemies()) {
                if (state.hp[i] * 4 <= rules.cats[i].maxHp && !rules.cats[i].isBoss()) {
                    weak.add(i);
                }
            }
            if (weak.isEmpty()) {
                show("* No one is ready to accept mercy yet. (25% HP or less)", this::toMenu);
            } else {
                pickTarget(Pending.SPARE, weak);
            }
        } else {                                            // MERCY > Flee
            if (canFlee) {
                show("* Your party ran away!", onFlee);
            } else {
                show("* You can't run from this fight!", this::toMenu);
            }
        }
    }

    private List<Integer> livingEnemies() {
        List<Integer> list = new ArrayList<>();
        for (int i = rules.numPlayers; i < rules.cats.length; i++) {
            if (state.alive(i)) {
                list.add(i);
            }
        }
        return list;
    }

    private void pickTarget(Pending what, List<Integer> options) {
        pending = what;
        targets = options;
        targetSel = 0;
        phase = Phase.TARGET;
    }

    private void confirmTarget() {
        int t = targets.get(targetSel);
        switch (pending) {
            case FIGHT:
                phase = Phase.FIGHT_BAR;
                barPos = 0;
                break;
            case SKILL: {
                Action a = new Action(Action.Type.SKILL, t);
                play(a, 0.9 + 0.2 * rng.nextDouble(), rollDodge(a));
                break;
            }
            case ITEM:
                play(new Action(Action.Type.ITEM, t), 1.0, false);
                break;
            case CHECK: {
                Cat e = rules.cats[t];
                String hunts = e.hunts.isEmpty() ? "" : "\n* It deals DOUBLE damage to " + huntList(e) + "!";
                show("* " + e.name.toUpperCase() + " - Lv" + e.level + " " + e.trait.label + " " + e.cls.label
                        + "  HP " + state.hp[t] + "/" + e.maxHp + "  ATK " + e.atk + "  DEF " + e.def
                        + "  SPD " + e.spd + hunts, this::toMenu);
                break;
            }
            default: { // SPARE
                Cat e = rules.cats[t];
                state = rules.spare(state, t);
                spared.add(t);
                show("* You spared " + e.name + ". It looks at you differently now...", this::nextTurn);
            }
        }
    }

    private static String huntList(Cat e) {
        StringBuilder sb = new StringBuilder();
        for (CatClass c : e.hunts) {
            if (sb.length() > 0) {
                sb.append(" and ");
            }
            sb.append(c.label).append("s");
        }
        return sb.toString();
    }

    /** The timing bar was stopped (or ran out). */
    private void strike(boolean pressed) {
        double center = BAR_W / 2.0;
        double accuracy = pressed ? 1.0 - Math.abs(barPos - center) / center : 0;
        double roll = accuracy < 0.08 ? 0.05 : 0.7 + 0.9 * accuracy; // perfect hit = 1.6x
        Action a = new Action(Action.Type.ATTACK, targets.get(targetSel));
        play(a, roll, rollDodge(a));
    }

    // ------------------------------------------------------------------
    // Input + update
    // ------------------------------------------------------------------

    @Override
    public void keyPressed(KeyEvent e) {
        switch (phase) {
            case TEXT:
                if (!tw.done()) {
                    if (isConfirm(e) || isCancel(e)) {
                        tw.finish();
                    }
                } else if (isConfirm(e) && afterText != null) {
                    Runnable r = afterText;
                    afterText = null;
                    r.run();
                }
                break;
            case MENU:
                if (isLeft(e)) {
                    button = (button + 3) % 4;
                } else if (isRight(e)) {
                    button = (button + 1) % 4;
                } else if (isConfirm(e)) {
                    chooseButton();
                }
                break;
            case SUBMENU:
                if (isUp(e)) {
                    subSelected = (subSelected + subOptions.length - 1) % subOptions.length;
                } else if (isDown(e)) {
                    subSelected = (subSelected + 1) % subOptions.length;
                } else if (isCancel(e)) {
                    toMenu();
                } else if (isConfirm(e)) {
                    chooseSub();
                }
                break;
            case TARGET:
                if (isLeft(e) || isUp(e)) {
                    targetSel = (targetSel + targets.size() - 1) % targets.size();
                } else if (isRight(e) || isDown(e)) {
                    targetSel = (targetSel + 1) % targets.size();
                } else if (isCancel(e)) {
                    toMenu();
                } else if (isConfirm(e)) {
                    confirmTarget();
                }
                break;
            case FIGHT_BAR:
                if (isConfirm(e)) {
                    strike(true);
                }
                break;
            default:
        }
    }

    @Override
    public void update() {
        super.update();
        tw.update();
        if (phase == Phase.FIGHT_BAR) {
            barPos += 4.2;
            if (barPos >= BAR_W) {
                strike(false);
            }
        }
        for (int i = 0; i < hitTimer.length; i++) {
            if (hitTimer[i] > 0) {
                hitTimer[i]--;
            }
            if (popTimer[i] > 0) {
                popTimer[i]--;
            }
        }
        if (bannerTimer > 0) {
            bannerTimer--;
        }
    }

    // ------------------------------------------------------------------
    // Drawing
    //
    //   y   0-30   backdrop strip + the name of the last move
    //   y  32-134  battlefield: enemies on the LEFT, your party on the RIGHT
    //   y 136-198  box: messages/menus (left) + party HP list (right)
    //   y 202-222  FIGHT / ACT / ITEM / MERCY
    //   y 226-236  AI line: alpha-beta vs minimax node counts
    // ------------------------------------------------------------------

    @Override
    public void draw(Graphics2D g) {
        drawBackdrop(g);
        drawEnemies(g);
        drawParty(g);

        // the bottom box: left = text/menus, right = party HP list
        Ui.box(g, 6, 136, 308, 62);
        g.setColor(Color.WHITE);
        g.fillRect(204, 138, 2, 58);
        if (phase == Phase.TEXT || phase == Phase.MENU) {
            Ui.typed(g, tw, 14, 142, 184, Color.WHITE);
        } else if (phase == Phase.SUBMENU) {
            Ui.options(g, subOptions, subSelected, 12, 143);
        } else if (phase == Phase.TARGET) {
            int t = targets.get(targetSel);
            Cat c = rules.cats[t];
            Ui.text(g, "* Choose a target  (Z ok, X back)", 14, 142, Ui.SMALL, Ui.GREY);
            Ui.text(g, c.name, 14, 156, Ui.FONT, Ui.YELLOW);
            Ui.text(g, c.cls.label + "   HP " + state.hp[t] + "/" + c.maxHp, 14, 170, Ui.SMALL, Color.WHITE);
        } else if (phase == Phase.FIGHT_BAR) {
            drawFightBar(g);
        }
        drawPartyList(g);
        drawButtons(g);
        if (lastAlphaBeta != null) {
            drawAiLine(g);
        }
    }

    /** A stone wall strip along the top, like an old-school battle backdrop. */
    private void drawBackdrop(Graphics2D g) {
        g.setColor(new Color(40, 40, 48));
        g.fillRect(0, 0, 320, 30);
        for (int x = 0; x < 320; x += 16) {
            g.setColor(new Color(110, 110, 120));
            g.fillRect(x + 2, 2, 12, 24);
            g.setColor(new Color(150, 150, 160));
            g.fillRect(x + 3, 3, 4, 22);
            g.setColor(new Color(70, 70, 80));
            for (int y = 6; y < 26; y += 5) {
                g.fillRect(x + 4 + (y % 3), y, 6, 1);
            }
            g.setColor(new Color(180, 180, 190));
            g.fillRect(x + 1, 25, 14, 3);
        }
        g.setColor(new Color(20, 20, 26));
        g.fillRect(0, 28, 320, 2);
        if (bannerTimer > 0 && !banner.isEmpty()) {
            int w = Ui.width(g, banner, Ui.FONT) + 16;
            Ui.box(g, 160 - w / 2, 6, w, 18);
            Ui.centered(g, banner, 160, 10, Ui.FONT, Color.WHITE);
        }
    }

    /** Where enemy i stands: {centre x, feet y, size}. Bosses are double size. */
    private int[] enemySpot(int i) {
        int k = i - rules.numPlayers;
        int bossIndex = -1;
        for (int j = rules.numPlayers; j < rules.cats.length; j++) {
            if (rules.cats[j].isBoss()) {
                bossIndex = j;
                break;
            }
        }
        if (bossIndex < 0) {
            int[][] grid = {{50, 88}, {110, 88}, {70, 132}, {130, 132}};
            return new int[] {grid[k][0], grid[k][1], 1};
        }
        if (i == bossIndex) {
            return new int[] {62, 132, 2};
        }
        int[][] side = {{134, 72}, {156, 102}, {134, 132}};
        int n = i < bossIndex ? k : k - 1;
        return new int[] {side[n][0], side[n][1], 1};
    }

    /** Where your cat i stands: a diagonal line on the right, facing left. */
    private int[] partySpot(int i) {
        int x = 226 + i * 20;
        boolean active = i == actor() && phase != Phase.TEXT;
        return new int[] {active ? x - 14 : x, 66 + i * 22};
    }

    /** Draw a cat with your sprite, or a placeholder if there isn't one yet. */
    private void drawCat(Graphics2D g, Cat c, int cx, int bottom, int size, boolean faceLeft) {
        if (!Sprites.draw(g, c.sprite, cx, bottom, size, faceLeft)) {
            Art.cat(g, c.name, c.cls, cx, bottom, size * 2);
        }
    }

    private void drawEnemies(Graphics2D g) {
        int me = actor();
        for (int i = rules.numPlayers; i < rules.cats.length; i++) {
            Cat c = rules.cats[i];
            int[] p = enemySpot(i);
            int cx = p[0];
            int bottom = p[1];
            int size = p[2];
            int top = bottom - 36 * size;
            if (!state.alive(i)) {
                continue;
            }
            int shake = hitTimer[i] > 0 && hitTimer[i] % 4 < 2 ? 2 : 0;
            int bob = (int) Math.round(Math.sin((ticks + i * 20) * 0.06) * 1.2);
            drawCat(g, c, cx + shake, bottom + bob, size, false);
            Ui.bar(g, cx - 14, bottom + 1, 28, 2, state.hp[i], c.maxHp, Ui.GREEN, Ui.DARK);
            if (state.defending[i]) {
                Ui.text(g, "GUARD", cx - 12, top - 6, Ui.SMALL, new Color(80, 150, 255));
            } else if (state.taunter[PartyRules.ENEMY] == i) {
                Ui.text(g, "TAUNT", cx - 12, top - 6, Ui.SMALL, Ui.ORANGE);
            }
            if (i == me && phase == Phase.TEXT && bannerTimer > 0) {
                Ui.heart(g, cx - 3, top - 8); // who is acting
            }
            if (phase == Phase.TARGET && targets.get(targetSel) == i) {
                Ui.heart(g, cx - 20 * size - 6 + (ticks / 10) % 2, bottom - 20 * size);
            }
            if (popTimer[i] > 0) {
                Ui.centered(g, popup[i], cx, top - (50 - popTimer[i]) / 3, Ui.FONT, popupColor[i]);
            }
        }
    }

    private void drawParty(Graphics2D g) {
        for (int i = 0; i < rules.numPlayers; i++) {
            Cat c = rules.cats[i];
            int[] p = partySpot(i);
            int shake = hitTimer[i] > 0 && hitTimer[i] % 4 < 2 ? 2 : 0;
            if (state.alive(i)) {
                drawCat(g, c, p[0] + shake, p[1], 1, true);
            } else {
                Ui.text(g, "KO", p[0] - 5, p[1] - 12, Ui.SMALL, Ui.GREY);
            }
            if (state.defending[i]) {
                Ui.text(g, "GUARD", p[0] + 12, p[1] - 30, Ui.SMALL, new Color(80, 150, 255));
            } else if (state.taunter[PartyRules.PLAYER] == i) {
                Ui.text(g, "TAUNT", p[0] + 12, p[1] - 30, Ui.SMALL, Ui.ORANGE);
            }
            if (phase == Phase.TARGET && targets.get(targetSel) == i) {
                Ui.heart(g, p[0] - 26 + (ticks / 10) % 2, p[1] - 22);
            }
            if (popTimer[i] > 0) {
                Ui.centered(g, popup[i], p[0] - 24, p[1] - 30 - (50 - popTimer[i]) / 4, Ui.FONT, popupColor[i]);
            }
        }
    }

    /** Right side of the box: each cat's name and HP, like old JRPGs. */
    private void drawPartyList(Graphics2D g) {
        int me = actor();
        for (int i = 0; i < rules.numPlayers; i++) {
            Cat c = rules.cats[i];
            int y = 140 + i * 14;
            boolean active = i == me && phase != Phase.TEXT;
            Color nameColor = !state.alive(i) ? Ui.GREY : active ? Ui.YELLOW : Art.classColor(c.cls);
            if (active) {
                Ui.heart(g, 210, y + 2);
            }
            Ui.text(g, c.name, 219, y, Ui.SMALL, nameColor);
            String hp = state.alive(i) ? state.hp[i] + "/" + c.maxHp : "KO";
            Ui.text(g, hp, 309 - Ui.width(g, hp, Ui.SMALL), y, Ui.SMALL, state.alive(i) ? Color.WHITE : Ui.GREY);
            Ui.bar(g, 219, y + 9, 90, 2, state.hp[i], c.maxHp, Ui.YELLOW, Ui.RED);
        }
    }

    private void drawButtons(Graphics2D g) {
        int y = 202;
        boolean myTurn = phase == Phase.MENU || phase == Phase.SUBMENU || phase == Phase.TARGET
                || phase == Phase.FIGHT_BAR;
        for (int i = 0; i < 4; i++) {
            int x = 12 + i * 76;
            boolean sel = myTurn && i == button;
            Color c = sel ? Ui.YELLOW : Ui.ORANGE;
            g.setColor(c);
            g.drawRect(x, y, 68, 20);
            g.drawRect(x + 1, y + 1, 66, 18);
            if (sel) {
                Ui.heart(g, x + 6, y + 7);
            }
            Ui.text(g, BUTTONS[i], x + 18, y + 5, Ui.FONT, c);
        }
    }

    private void drawFightBar(Graphics2D g) {
        int y = 142;
        int h = 34;
        for (int i = 0; i < BAR_W; i++) {
            double d = Math.abs(i - BAR_W / 2.0) / (BAR_W / 2.0);
            g.setColor(new Color((int) (60 + 195 * d), (int) (220 - 160 * d), 40));
            int barH = (int) (h * (1 - d * 0.6));
            g.fillRect(BAR_X + i, y + (h - barH) / 2, 1, barH);
        }
        g.setColor(Color.WHITE);
        g.fillRect(BAR_X + BAR_W / 2 - 1, y, 2, h);
        int cx = BAR_X + (int) barPos;
        g.setColor(Color.BLACK);
        g.fillRect(cx - 3, y - 3, 7, h + 6);
        g.setColor(Color.WHITE);
        g.fillRect(cx - 2, y - 2, 5, h + 4);
        Ui.centered(g, "Press Z in the middle!", BAR_X + BAR_W / 2, 183, Ui.SMALL, Ui.YELLOW);
    }

    /** Under the buttons: what the enemy AI just searched. */
    private void drawAiLine(Graphics2D g) {
        PartyResult ab = lastAlphaBeta;
        PartyResult mm = lastMinimax;
        String line = String.format("Enemy AI (depth %d):  alpha-beta %,d nodes", ab.depth, ab.nodes);
        if (mm == null) {
            line += "  |  minimax counting...";
        } else {
            line += String.format("  |  minimax %,d  (%.0f%% saved)",
                    mm.nodes, 100.0 * (mm.nodes - ab.nodes) / mm.nodes);
        }
        Ui.centered(g, line, 160, 227, Ui.SMALL, new Color(150, 200, 255));
    }
}
