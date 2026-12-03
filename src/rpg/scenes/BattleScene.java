package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.Random;

import rpg.EnemyType;
import rpg.Game;
import rpg.GameData;
import rpg.ai.AlphaBeta;
import rpg.ai.BattleRules;
import rpg.ai.BattleState;
import rpg.ai.Minimax;
import rpg.ai.Move;
import rpg.ai.SearchResult;
import rpg.ui.Art;
import rpg.ui.Typewriter;
import rpg.ui.Ui;

/**
 * Undertale-style turn-based battle.
 *
 *   Player turn: FIGHT (timing bar) / ACT (Check, Defend) / ITEM (Bread) / MERCY (Spare, Flee)
 *   Enemy turn:  the enemy runs minimax AND alpha-beta on the current BattleState,
 *                plays alpha-beta's move, and we show both node counts on screen.
 *
 * The battle itself is just a BattleState + BattleRules, the exact same
 * classes the AI searches with. The game passes in real random damage; the
 * AI plans with average damage.
 */
public class BattleScene extends Scene {

    private enum Phase { TEXT, MENU, SUBMENU, FIGHT_BAR }

    private static final String[] BUTTONS = {"FIGHT", "ACT", "ITEM", "MERCY"};

    private final EnemyType enemy;
    private final BattleRules rules;
    private final Minimax minimax;
    private final AlphaBeta alphaBeta;
    private final Random rng = new Random();
    private BattleState state;

    private Phase phase = Phase.TEXT;
    private final Typewriter tw = new Typewriter();
    private Runnable afterText;

    private int button;          // selected FIGHT/ACT/ITEM/MERCY
    private String[] subOptions;
    private int subSelected;

    // timing bar
    private static final int BAR_X = 28;
    private static final int BAR_W = 264;
    private double barPos;

    // effects
    private int shake;
    private int hurtFlash;
    private String popup;
    private Color popupColor;
    private int popupTimer;

    // AI debug panel (TAB toggles)
    private boolean showAi = true;
    private SearchResult lastMinimax;
    private SearchResult lastAlphaBeta;

    public BattleScene(Game game, EnemyType enemy) {
        super(game);
        this.enemy = enemy;
        this.rules = enemy.rulesAgainst(data.weapon);
        this.minimax = new Minimax(rules);
        this.alphaBeta = new AlphaBeta(rules);
        this.state = new BattleState(data.hp, data.stamina, data.bread, enemy.maxHp, enemy.heals, false);
    }

    @Override
    public void enter() {
        if (enemy == EnemyType.HOLLOW_KING) {
            show("* ALERT! ALERT! The Hollow King has come!!\n* There's no running from this one.", this::toMenu);
        } else {
            show("* A " + enemy.label + " blocks the way!", this::toMenu);
        }
    }

    // ------------------------------------------------------------------
    // Flow helpers
    // ------------------------------------------------------------------

    /** Show a message; when the player presses Z, run `next`. */
    private void show(String message, Runnable next) {
        phase = Phase.TEXT;
        tw.set(message);
        afterText = next;
    }

    private void toMenu() {
        phase = Phase.MENU;
        tw.set(flavorText());
    }

    private String flavorText() {
        if (state.enemyHp <= enemy.maxHp / 4) {
            return "* The " + enemy.label + " is wavering. Maybe it would accept MERCY...";
        }
        if (enemy == EnemyType.HOLLOW_KING) {
            return "* The Hollow King stares at you with empty eyes.";
        }
        return "* The " + enemy.label + " rustles menacingly.";
    }

    private void syncToData() {
        data.hp = state.playerHp;
        data.stamina = state.playerStamina;
        data.bread = state.playerItems;
    }

    // ------------------------------------------------------------------
    // Player turn
    // ------------------------------------------------------------------

    private void chooseButton() {
        switch (button) {
            case 0: // FIGHT
                if (state.playerStamina < BattleRules.ATTACK_STAMINA_COST) {
                    show("* You're too tired to swing! DEFEND (in ACT) to recover stamina.", this::toMenu);
                } else {
                    phase = Phase.FIGHT_BAR;
                    barPos = 0;
                }
                break;
            case 1: // ACT
                openSub("Check", "Defend");
                break;
            case 2: // ITEM
                if (state.playerItems <= 0) {
                    show("* You don't have any items. (Buy Bread at the tavern.)", this::toMenu);
                } else {
                    openSub("Bread x" + state.playerItems + "  (+" + GameData.BREAD_HEAL + " HP)");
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
        if (button == 1 && subSelected == 0) {          // ACT > Check
            show("* " + enemy.label.toUpperCase() + " - HP " + state.enemyHp + "/" + enemy.maxHp
                    + "  ATK " + enemy.minDamage + "-" + enemy.maxDamage + "  Heals left: " + state.enemyHeals
                    + "\n* " + enemy.description
                    + "\n* It thinks " + enemy.searchDepth + " turns ahead.", this::toMenu);
        } else if (button == 1) {                        // ACT > Defend
            playerMove(Move.DEFEND, 0);
        } else if (button == 2) {                        // ITEM > Bread
            if (state.playerHp >= rules.playerMaxHp) {
                show("* You're already at full HP.", this::toMenu);
            } else {
                playerMove(Move.ITEM, 0);
            }
        } else if (subSelected == 0) {                   // MERCY > Spare
            if (state.enemyHp <= enemy.maxHp / 4) {
                syncToData();
                show("* You spared the " + enemy.label + ".", this::enemySpared);
            } else {
                state = rules.skipPlayerTurn(state);
                show("* You offered mercy... but the " + enemy.label + " isn't ready to give up.",
                        this::enemyTurn);
            }
        } else {                                         // MERCY > Flee
            if (enemy.canFlee) {
                syncToData();
                show("* You ran away!", () -> game.setScene(new TownScene(game, TownScene.Spawn.FOREST)));
            } else {
                show("* You can't run from the Hollow King!", this::toMenu);
            }
        }
    }

    /** The timing bar was stopped (or ran out). */
    private void strike(boolean pressed) {
        double center = BAR_W / 2.0;
        double accuracy = pressed ? 1.0 - Math.abs(barPos - center) / center : 0;
        int damage = 0;
        if (accuracy > 0.08) {
            int roll = data.weapon.minDamage + rng.nextInt(data.weapon.maxDamage - data.weapon.minDamage + 1);
            damage = Math.max(1, (int) Math.round(roll * (0.4 + 0.8 * accuracy)));
        }
        playerMove(Move.ATTACK, damage);
    }

    private void playerMove(Move move, int damage) {
        BattleState before = state;
        state = rules.apply(state, move, damage);
        String msg;
        if (move == Move.ATTACK) {
            int dealt = before.enemyHp - state.enemyHp;
            if (dealt == 0) {
                msg = "* MISS! Your " + data.weapon.label + " hit nothing but air.";
                pop("MISS", Ui.GREY);
            } else {
                msg = "* You strike with your " + data.weapon.label + " for " + dealt + " damage!";
                if (before.enemyDefending) {
                    msg += "\n* Its shield halved the blow.";
                }
                pop("-" + dealt, Ui.RED);
                shake = 20;
            }
        } else if (move == Move.DEFEND) {
            msg = "* You brace yourself. Next hit is halved. (+" + BattleRules.DEFEND_STAMINA_GAIN + " stamina)";
        } else {
            msg = "* You ate the Bread. Recovered " + (state.playerHp - before.playerHp) + " HP!";
        }

        if (state.enemyHp <= 0) {
            show(msg, this::enemyDefeated);
        } else {
            show(msg, this::enemyTurn);
        }
    }

    // ------------------------------------------------------------------
    // Enemy turn: THE AI
    // ------------------------------------------------------------------

    private void enemyTurn() {
        // Run both searches on the same state so we can compare node counts.
        lastMinimax = minimax.chooseMove(state, enemy.searchDepth);
        lastAlphaBeta = alphaBeta.chooseMove(state, enemy.searchDepth);
        Move move = lastAlphaBeta.move;
        System.out.println("[AI] " + state);
        System.out.println("     " + lastMinimax);
        System.out.println("     " + lastAlphaBeta);

        int damage = 0;
        if (move == Move.ATTACK) {
            damage = enemy.minDamage + rng.nextInt(enemy.maxDamage - enemy.minDamage + 1);
        }
        BattleState before = state;
        state = rules.apply(state, move, damage);

        String msg;
        String name = "The " + enemy.label.replace("The ", "");
        if (move == Move.ATTACK) {
            int taken = before.playerHp - state.playerHp;
            msg = enemy == EnemyType.HOLLOW_KING
                    ? "* " + name + " swings his scepter! You take " + taken + " damage."
                    : "* " + name + " fires its thorns! You take " + taken + " damage.";
            if (before.playerDefending) {
                msg += "\n* Your guard halved it.";
            }
            hurtFlash = 12;
        } else if (move == Move.DEFEND) {
            msg = "* " + name + " raises a shield. Your next hit will be halved.";
        } else {
            msg = "* " + name + " recovers " + (state.enemyHp - before.enemyHp) + " HP!";
            pop("+" + (state.enemyHp - before.enemyHp), Ui.GREEN);
        }

        if (state.playerHp <= 0) {
            show(msg, () -> {
                syncToData();
                game.setScene(new GameOverScene(game));
            });
        } else {
            show(msg, this::toMenu);
        }
    }

    // ------------------------------------------------------------------
    // Endings
    // ------------------------------------------------------------------

    private void enemyDefeated() {
        syncToData();
        if (enemy == EnemyType.THORNLING) {
            data.gold += 30;
            show("* The Thornling crumbles into leaves. You won! (+30G)\n* ...The ground is shaking.",
                    () -> game.setScene(new BattleScene(game, EnemyType.HOLLOW_KING)));
        } else {
            game.setScene(new VictoryScene(game, false));
        }
    }

    private void enemySpared() {
        if (enemy == EnemyType.THORNLING) {
            show("* The Thornling rolls away happily.\n* ...The ground is shaking.",
                    () -> game.setScene(new BattleScene(game, EnemyType.HOLLOW_KING)));
        } else {
            game.setScene(new VictoryScene(game, true));
        }
    }

    // ------------------------------------------------------------------
    // Input + update
    // ------------------------------------------------------------------

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_TAB) {
            showAi = !showAi;
            return;
        }
        switch (phase) {
            case TEXT:
                if (!tw.done()) {
                    if (isConfirm(e) || isCancel(e)) {
                        tw.finish();
                    }
                } else if (isConfirm(e)) {
                    Runnable r = afterText;
                    afterText = null;
                    if (r != null) {
                        r.run();
                    }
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
        if (shake > 0) shake--;
        if (hurtFlash > 0) hurtFlash--;
        if (popupTimer > 0) popupTimer--;
    }

    private void pop(String text, Color color) {
        popup = text;
        popupColor = color;
        popupTimer = 50;
    }

    // ------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------

    @Override
    public void draw(Graphics2D g) {
        if (hurtFlash > 0 && hurtFlash % 4 < 2) {
            g.setColor(new Color(90, 0, 0));
            g.fillRect(0, 0, 320, 240);
        }

        drawAiPanel(g);

        // enemy
        int sx = shake > 0 ? (shake % 4 < 2 ? -3 : 3) : 0;
        if (enemy == EnemyType.HOLLOW_KING) {
            Art.hollowKing(g, 160 + sx, 66, ticks, state.enemyDefending, state.enemyHp <= enemy.maxHp / 2);
        } else {
            Art.thornling(g, 160 + sx, 64, ticks, state.enemyDefending);
        }
        // enemy HP (top right)
        String hpText = state.enemyHp + "/" + enemy.maxHp;
        Ui.text(g, enemy.label, 316 - Ui.width(g, enemy.label, Ui.SMALL), 3, Ui.SMALL, Color.WHITE);
        Ui.bar(g, 236, 13, 80, 5, state.enemyHp, enemy.maxHp, Ui.GREEN, Ui.DARK);
        Ui.text(g, hpText, 316 - Ui.width(g, hpText, Ui.SMALL), 20, Ui.SMALL, Color.WHITE);
        if (state.enemyHeals > 0) {
            Ui.text(g, "heals: " + state.enemyHeals, 236, 20, Ui.SMALL, Ui.GREEN);
        }

        if (popupTimer > 0) {
            Ui.centered(g, popup, 210, 50 - (50 - popupTimer) / 3, Ui.FONT, popupColor);
        }

        // battle box
        Ui.box(g, 16, 114, 288, 72);
        if (phase == Phase.TEXT || phase == Phase.MENU) {
            Ui.typed(g, tw, 26, 122, 268, Color.WHITE);
        } else if (phase == Phase.SUBMENU) {
            Ui.options(g, subOptions, subSelected, 26, 124);
        } else if (phase == Phase.FIGHT_BAR) {
            drawFightBar(g);
        }

        drawStatus(g);
        drawButtons(g);
    }

    private void drawFightBar(Graphics2D g) {
        int y = 124;
        int h = 40;
        // coloured target: red at the edges, green in the middle
        for (int i = 0; i < BAR_W; i++) {
            double d = Math.abs(i - BAR_W / 2.0) / (BAR_W / 2.0);
            int r = (int) (60 + 195 * d);
            int gg = (int) (220 - 160 * d);
            g.setColor(new Color(r, gg, 40));
            int barH = (int) (h * (1 - d * 0.6));
            g.fillRect(BAR_X + i, y + (h - barH) / 2, 1, barH);
        }
        g.setColor(Color.WHITE);
        g.fillRect(BAR_X + BAR_W / 2 - 1, y, 2, h);
        // the moving cursor
        int cx = BAR_X + (int) barPos;
        g.setColor(Color.BLACK);
        g.fillRect(cx - 3, y - 4, 7, h + 8);
        g.setColor(Color.WHITE);
        g.fillRect(cx - 2, y - 3, 5, h + 6);
        Ui.text(g, "Press Z when the bar is in the middle!", 82, 171, Ui.SMALL, Ui.YELLOW);
    }

    private void drawStatus(Graphics2D g) {
        int y = 190;
        Ui.text(g, data.name.toUpperCase(), 18, y, Ui.FONT, Color.WHITE);
        Ui.text(g, "HP", 108, y, Ui.SMALL, Color.WHITE);
        Ui.bar(g, 122, y + 1, 50, 8, state.playerHp, rules.playerMaxHp, Ui.YELLOW, Ui.RED);
        Ui.text(g, state.playerHp + "/" + rules.playerMaxHp, 176, y, Ui.SMALL, Color.WHITE);
        Ui.text(g, "ST", 218, y, Ui.SMALL, Color.WHITE);
        Ui.bar(g, 232, y + 1, 36, 8, state.playerStamina, rules.playerMaxStamina, Ui.GREEN, Ui.DARK);
        Ui.text(g, "" + state.playerStamina, 272, y, Ui.SMALL, Color.WHITE);
        if (state.playerDefending) {
            Ui.text(g, "GUARD", 288, y + 9, Ui.SMALL, new Color(80, 150, 255));
        }
    }

    private void drawButtons(Graphics2D g) {
        int y = 208;
        for (int i = 0; i < 4; i++) {
            int x = 16 + i * 74;
            boolean sel = (phase == Phase.MENU || phase == Phase.SUBMENU) && i == button;
            Color c = sel ? Ui.YELLOW : Ui.ORANGE;
            g.setColor(c);
            g.drawRect(x, y, 66, 24);
            g.drawRect(x + 1, y + 1, 64, 22);
            if (sel) {
                Ui.heart(g, x + 6, y + 9);
            } else {
                buttonIcon(g, i, x + 6, y + 8, c);
            }
            Ui.text(g, BUTTONS[i], x + 18, y + 7, Ui.FONT, c);
        }
    }

    /** Small icon on each button (shown when the heart isn't there). */
    private void buttonIcon(Graphics2D g, int which, int x, int y, Color c) {
        g.setColor(c);
        switch (which) {
            case 0: // sword
                g.drawLine(x, y + 7, x + 7, y);
                g.drawLine(x + 1, y + 4, x + 3, y + 6);
                break;
            case 1: // speech bubble
                g.drawRect(x, y, 7, 5);
                g.drawLine(x + 2, y + 6, x + 1, y + 7);
                break;
            case 2: // bag
                g.fillRect(x + 1, y + 2, 6, 6);
                g.drawLine(x + 3, y, x + 4, y);
                break;
            default: // x
                g.drawLine(x, y, x + 7, y + 7);
                g.drawLine(x + 7, y, x, y + 7);
        }
    }

    /** Top-left panel showing what the AI just did. Great for the demo. */
    private void drawAiPanel(Graphics2D g) {
        if (!showAi) {
            Ui.text(g, "[TAB] show AI", 4, 3, Ui.SMALL, Ui.GREY);
            return;
        }
        Color c = new Color(150, 200, 255);
        Ui.text(g, "ENEMY AI  depth " + enemy.searchDepth + "   [TAB] hide", 4, 3, Ui.SMALL, c);
        if (lastAlphaBeta == null) {
            Ui.text(g, "waiting for first enemy turn...", 4, 12, Ui.SMALL, Ui.GREY);
            return;
        }
        double saved = 100.0 * (lastMinimax.nodes - lastAlphaBeta.nodes) / lastMinimax.nodes;
        Ui.text(g, "chose " + lastAlphaBeta.move + " (score " + lastAlphaBeta.score + ")", 4, 12, Ui.SMALL, Color.WHITE);
        Ui.text(g, "minimax " + lastMinimax.nodes + " nodes", 4, 21, Ui.SMALL, Ui.GREY);
        Ui.text(g, String.format("alpha-beta %d nodes (-%.0f%%)", lastAlphaBeta.nodes, saved), 4, 30, Ui.SMALL, Ui.YELLOW);
    }
}
