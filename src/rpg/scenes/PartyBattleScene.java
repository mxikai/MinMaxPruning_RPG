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
    private static final int BAR_X = 28;
    private static final int BAR_W = 264;
    private double barPos;

    // effects
    private final int[] hitTimer;
    private final String[] popup;
    private final Color[] popupColor;
    private final int[] popTimer;

    // AI stats for the on-screen line
    private boolean showAiLine;
    private PartyResult lastAlphaBeta;
    private volatile PartyResult lastMinimax;
    private volatile int aiTurnId;

    public PartyBattleScene(Game game, PartyRules rules, int items, int enemyDepth,
                            boolean canFlee, String intro) {
        super(game);
        this.rules = rules;
        this.enemyDepth = enemyDepth;
        this.canFlee = canFlee;
        this.intro = intro;
        this.alphaBeta = new PartyAlphaBeta(rules);
        this.state = rules.start(items);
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
                && (a.type == Action.Type.ATTACK || a.type == Action.Type.SKILL)
                && isEnemy(a.target) != isEnemy(actor())
                && rng.nextDouble() < Trait.DODGE_CHANCE;
    }

    private void play(Action a, double roll, boolean dodged) {
        int me = actor();
        PartyState before = state;
        state = rules.apply(state, a, roll, dodged);
        String msg = "* " + PartyBenchmark.describe(rules, before, state, me, a);
        if (dodged) {
            msg = "* " + rules.cats[a.target].name + " dodged " + rules.cats[me].name + "'s attack! (Lucky)";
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
        double roll = accuracy < 0.08 ? 0.05 : 0.4 + 0.8 * accuracy;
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
    }

    // ------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------

    @Override
    public void draw(Graphics2D g) {
        drawEnemies(g);

        Ui.box(g, 16, 112, 288, 64);
        if (phase == Phase.TEXT || phase == Phase.MENU) {
            Ui.typed(g, tw, 26, 119, 268, Color.WHITE);
            if (showAiLine && phase == Phase.TEXT) {
                drawAiLine(g);
            }
        } else if (phase == Phase.SUBMENU) {
            Ui.options(g, subOptions, subSelected, 26, 121);
        } else if (phase == Phase.TARGET) {
            int t = targets.get(targetSel);
            Cat c = rules.cats[t];
            Ui.text(g, "* Choose a target   (arrows, Z = ok, X = back)", 26, 119, Ui.SMALL, Ui.GREY);
            Ui.text(g, c.name + "  -  " + c.cls.label + "   HP " + state.hp[t] + "/" + c.maxHp, 26, 134, Ui.FONT, Ui.YELLOW);
        } else if (phase == Phase.FIGHT_BAR) {
            drawFightBar(g);
        }

        drawParty(g);
        drawButtons(g);
    }

    /** Where enemy number k (0-based among enemies) stands. */
    private int enemyX(int i) {
        int m = rules.cats.length - rules.numPlayers;
        int k = i - rules.numPlayers;
        return (int) Math.round(160 + (k - (m - 1) / 2.0) * 74);
    }

    private void drawEnemies(Graphics2D g) {
        int me = actor();
        for (int i = rules.numPlayers; i < rules.cats.length; i++) {
            Cat c = rules.cats[i];
            int x = enemyX(i);
            if (state.alive(i)) {
                int shake = hitTimer[i] > 0 && hitTimer[i] % 4 < 2 ? 2 : 0;
                int scale = c.isBoss() ? 3 : 2;
                int bob = (int) Math.round(Math.sin((ticks + i * 20) * 0.06) * 1.5);
                Art.cat(g, c.name, c.cls, x + shake, 88 + bob, scale);
                if (state.defending[i]) {
                    Ui.text(g, "GUARD", x + 14, 40, Ui.SMALL, new Color(80, 150, 255));
                }
                if (state.taunter[PartyRules.ENEMY] == i) {
                    Ui.text(g, "TAUNT", x + 14, 48, Ui.SMALL, Ui.ORANGE);
                }
            } else {
                Ui.centered(g, "KO", x, 70, Ui.FONT, Ui.GREY);
            }
            Color nameColor = (i == me && phase == Phase.TEXT && showAiLine) ? Ui.YELLOW : Color.WHITE;
            Ui.centered(g, c.name, x, 91, Ui.SMALL, state.alive(i) ? nameColor : Ui.GREY);
            Ui.bar(g, x - 25, 101, 50, 4, state.hp[i], c.maxHp, Ui.GREEN, Ui.DARK);
            if (phase == Phase.TARGET && targets.get(targetSel) == i) {
                Ui.heart(g, x - 3, 88 - 15 * (c.isBoss() ? 3 : 2) - 10 + (ticks / 10) % 2);
            }
            if (popTimer[i] > 0) {
                Ui.centered(g, popup[i], x, 30 - (50 - popTimer[i]) / 3, Ui.FONT, popupColor[i]);
            }
        }
    }

    private void drawParty(Graphics2D g) {
        int me = actor();
        for (int i = 0; i < rules.numPlayers; i++) {
            Cat c = rules.cats[i];
            int x = 8 + i * 77;
            int y = 180;
            boolean active = i == me && phase != Phase.TEXT;
            boolean targeted = phase == Phase.TARGET && targets.get(targetSel) == i;
            g.setColor(Color.BLACK);
            g.fillRect(x, y, 73, 28);
            g.setColor(targeted ? Ui.RED : active ? Ui.YELLOW : Ui.GREY);
            g.drawRect(x, y, 72, 27);
            int shake = hitTimer[i] > 0 && hitTimer[i] % 4 < 2 ? 1 : 0;
            Color text = state.alive(i) ? Color.WHITE : Ui.GREY;
            // name in its class colour (yellow while it's this cat's turn)
            Color nameColor = !state.alive(i) ? Ui.GREY : active ? Ui.YELLOW : Art.classColor(c.cls);
            Ui.text(g, c.name, x + 4 + shake, y + 2, Ui.SMALL, nameColor);
            String hp = state.alive(i) ? state.hp[i] + "/" + c.maxHp : "KO";
            Ui.text(g, hp, x + 4, y + 10, Ui.SMALL, text);
            if (state.defending[i]) {
                Ui.text(g, "GUARD", x + 69 - Ui.width(g, "GUARD", Ui.SMALL), y + 10, Ui.SMALL, new Color(80, 150, 255));
            } else if (state.taunter[PartyRules.PLAYER] == i) {
                Ui.text(g, "TAUNT", x + 69 - Ui.width(g, "TAUNT", Ui.SMALL), y + 10, Ui.SMALL, Ui.ORANGE);
            }
            Ui.bar(g, x + 4, y + 21, 64, 3, state.hp[i], c.maxHp, Ui.YELLOW, Ui.RED);
            if (targeted) {
                Ui.heart(g, x + 33, y - 8 + (ticks / 10) % 2);
            }
            if (popTimer[i] > 0) {
                Ui.centered(g, popup[i], x + 36, y - 12 - (50 - popTimer[i]) / 4, Ui.FONT, popupColor[i]);
            }
        }
    }

    private void drawButtons(Graphics2D g) {
        int y = 213;
        boolean myTurn = phase == Phase.MENU || phase == Phase.SUBMENU || phase == Phase.TARGET
                || phase == Phase.FIGHT_BAR;
        for (int i = 0; i < 4; i++) {
            int x = 12 + i * 76;
            boolean sel = myTurn && i == button;
            Color c = sel ? Ui.YELLOW : Ui.ORANGE;
            g.setColor(c);
            g.drawRect(x, y, 68, 22);
            g.drawRect(x + 1, y + 1, 66, 20);
            if (sel) {
                Ui.heart(g, x + 6, y + 8);
            }
            Ui.text(g, BUTTONS[i], x + 18, y + 6, Ui.FONT, c);
        }
    }

    private void drawFightBar(Graphics2D g) {
        int y = 120;
        int h = 40;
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
        g.fillRect(cx - 3, y - 4, 7, h + 8);
        g.setColor(Color.WHITE);
        g.fillRect(cx - 2, y - 3, 5, h + 6);
        Ui.centered(g, "Press Z when the bar is in the middle!", 160, 165, Ui.SMALL, Ui.YELLOW);
    }

    /** The bottom line of the battle box after an enemy moves. */
    private void drawAiLine(Graphics2D g) {
        PartyResult ab = lastAlphaBeta;
        PartyResult mm = lastMinimax;
        String line = String.format("AI depth %d  |  alpha-beta: %,d nodes", ab.depth, ab.nodes);
        if (mm == null) {
            line += "  |  minimax: counting...";
        } else {
            line += String.format("  |  minimax: %,d  (%.0f%% saved)",
                    mm.nodes, 100.0 * (mm.nodes - ab.nodes) / mm.nodes);
        }
        Ui.text(g, line, 26, 165, Ui.SMALL, new Color(150, 200, 255));
    }
}