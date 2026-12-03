package rpg.ai;

import java.util.ArrayList;
import java.util.List;

/**
 * The rules of a battle: which moves are legal, what a move does, and how
 * good a position is for the enemy (the evaluation function).
 *
 * The game and the AI share these rules. The only difference is damage:
 * the game passes in a real random roll, while the search uses the
 * AVERAGE damage, because plain minimax can't plan around dice.
 */
public final class BattleRules {

    public static final int ATTACK_STAMINA_COST = 5;
    public static final int DEFEND_STAMINA_GAIN = 20;

    /** Score for a won/lost battle. Far bigger than any HP difference. */
    public static final int WIN_SCORE = 100_000;

    public final int playerMaxHp;
    public final int playerMaxStamina;
    public final int playerAvgDamage;
    public final int itemHeal;

    public final int enemyMaxHp;
    public final int enemyAvgDamage;
    public final int enemyHealAmount;

    public BattleRules(int playerMaxHp, int playerMaxStamina, int playerAvgDamage, int itemHeal,
                       int enemyMaxHp, int enemyAvgDamage, int enemyHealAmount) {
        this.playerMaxHp = playerMaxHp;
        this.playerMaxStamina = playerMaxStamina;
        this.playerAvgDamage = playerAvgDamage;
        this.itemHeal = itemHeal;
        this.enemyMaxHp = enemyMaxHp;
        this.enemyAvgDamage = enemyAvgDamage;
        this.enemyHealAmount = enemyHealAmount;
    }

    public boolean isTerminal(BattleState s) {
        return s.playerHp <= 0 || s.enemyHp <= 0;
    }

    /**
     * Legal moves for whoever's turn it is. Order matters for alpha-beta:
     * trying ATTACK first usually finds a good bound early, so more
     * branches get pruned.
     */
    public List<Move> legalMoves(BattleState s) {
        List<Move> moves = new ArrayList<>(3);
        if (isTerminal(s)) {
            return moves;
        }
        if (s.enemyTurn) {
            moves.add(Move.ATTACK);
            // The enemy can't defend two turns in a row. Without this rule it
            // could stall forever behind its shield against a strong weapon.
            if (!s.enemyDefending) {
                moves.add(Move.DEFEND);
            }
            if (s.enemyHeals > 0 && s.enemyHp < enemyMaxHp) {
                moves.add(Move.HEAL);
            }
        } else {
            if (s.playerStamina >= ATTACK_STAMINA_COST) {
                moves.add(Move.ATTACK);
            }
            moves.add(Move.DEFEND);
            if (s.playerItems > 0 && s.playerHp < playerMaxHp) {
                moves.add(Move.ITEM);
            }
        }
        return moves;
    }

    /** Apply a move using AVERAGE damage. This is what the search uses. */
    public BattleState apply(BattleState s, Move m) {
        int damage = s.enemyTurn ? enemyAvgDamage : playerAvgDamage;
        return apply(s, m, damage);
    }

    /**
     * Apply a move with a specific damage number (the real roll in the game).
     * Returns a NEW state; the old one is untouched.
     */
    public BattleState apply(BattleState s, Move m, int damage) {
        BattleState n = s.copy();
        if (s.enemyTurn) {
            n.enemyDefending = false; // last turn's guard drops
            switch (m) {
                case ATTACK:
                    n.playerHp = Math.max(0, n.playerHp - (n.playerDefending ? damage / 2 : damage));
                    break;
                case DEFEND:
                    n.enemyDefending = true;
                    break;
                case HEAL:
                    n.enemyHp = Math.min(enemyMaxHp, n.enemyHp + enemyHealAmount);
                    n.enemyHeals--;
                    break;
                default:
                    throw new IllegalArgumentException("The enemy can't use " + m);
            }
        } else {
            n.playerDefending = false;
            switch (m) {
                case ATTACK:
                    n.enemyHp = Math.max(0, n.enemyHp - (n.enemyDefending ? damage / 2 : damage));
                    n.playerStamina -= ATTACK_STAMINA_COST;
                    break;
                case DEFEND:
                    n.playerDefending = true;
                    n.playerStamina = Math.min(playerMaxStamina, n.playerStamina + DEFEND_STAMINA_GAIN);
                    break;
                case ITEM:
                    n.playerHp = Math.min(playerMaxHp, n.playerHp + itemHeal);
                    n.playerItems--;
                    break;
                default:
                    throw new IllegalArgumentException("The player can't use " + m);
            }
        }
        n.enemyTurn = !s.enemyTurn;
        return n;
    }

    /** The player wastes their turn (e.g. a failed Spare). */
    public BattleState skipPlayerTurn(BattleState s) {
        BattleState n = s.copy();
        n.playerDefending = false;
        n.enemyTurn = true;
        return n;
    }

    /**
     * Evaluation function, from the ENEMY's point of view (enemy = MAX).
     *
     *  - A win is worth WIN_SCORE, a loss -WIN_SCORE. Adding depthLeft makes
     *    the AI prefer FASTER wins and SLOWER losses.
     *  - Otherwise: enemy HP minus player HP, plus the value of the heals
     *    each side still holds. A heal counts for 60% of what it restores,
     *    so the enemy saves its heals until it is actually hurt instead of
     *    spending one after a scratch.
     */
    public int evaluate(BattleState s, int depthLeft) {
        if (s.playerHp <= 0) {
            return WIN_SCORE + depthLeft;
        }
        if (s.enemyHp <= 0) {
            return -WIN_SCORE - depthLeft;
        }
        int score = s.enemyHp - s.playerHp;
        score += s.enemyHeals * enemyHealAmount * 6 / 10;
        score -= s.playerItems * itemHeal * 6 / 10;
        return score;
    }
}
