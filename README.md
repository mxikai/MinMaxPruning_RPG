# Crown of the Hollow King

A small Undertale-inspired pixel RPG in Java (Swing). Its enemies choose their moves with **minimax and alpha-beta pruning**.

CSC171 project by Kate Mikaela R. Dagohoy. It's a remake of my high school text-based Java RPG.

![Boss battle](docs/screenshots/18_boss.png)

## Running it

You need Java 11 or newer. No libraries are required.

**Command line**

```bash
# macOS / Linux
./run.sh

# Windows
run.bat
```

You can also do it by hand:

```bash
javac -d out $(find src -name "*.java")     # Windows: see run.bat
java -cp out rpg.Main                        # the game
java -cp out rpg.Benchmark 10                # minimax vs alpha-beta table (for the paper)
```

**NetBeans / IntelliJ:** create a new Java project, put the `src` folder in it as the source root, and run `rpg.Main`.

## Controls

| Key | Action |
|---|---|
| Arrow keys / WASD | Move, choose options |
| Z / Enter / Space | Confirm, next line |
| X / Esc | Back |
| TAB (in battle) | Show/hide the AI panel |

## The game

Same story as the original. The innkeeper wakes you up, and you earn gold chopping wood for the old couple (west). You buy a weapon at the Guild (east), then head into the forest (south). There you fight the Thornling and then the boss, **the Hollow King**. Bring his crown back to the tavern to win premium breakfast forever.

Battles work like Undertale's:

- **FIGHT**: a timing bar. Stop it near the middle for more damage.
- **ACT**: *Check* (enemy stats) or *Defend* (halves the next hit, +20 stamina).
- **ITEM**: eat Bread (+30 HP). You can buy more at the tavern.
- **MERCY**: *Spare* works once the enemy is at 25% HP or less, and it leads to a different ending. *Flee* works on the Thornling only.

## The AI

| Proposal | Code |
|---|---|
| State: player HP, enemy HP, stamina, whose turn | `rpg/ai/BattleState.java` |
| Moves: enemy attack/defend/heal, player attack/defend/item | `rpg/ai/Move.java`, `BattleRules.legalMoves()` |
| Evaluation: enemy HP − player HP, ± huge score for a win/loss | `BattleRules.evaluate()` |
| Minimax | `rpg/ai/Minimax.java` |
| Alpha-beta pruning | `rpg/ai/AlphaBeta.java` |
| Average damage in the search, real random roll in the game | `BattleRules.apply(state, move)` vs `apply(state, move, damage)` |
| Logged node counts for both | `BattleScene.enemyTurn()` (console + on-screen panel), `Benchmark.java`, the **AI Lab** screen |

On every enemy turn, the game runs **both** searches on the same state. It plays alpha-beta's move and shows both node counts on screen and in the console. The two searches always agree on the move and the score. Alpha-beta just looks at fewer nodes.

Rules I added so the AI behaves well:

- **The enemy can't Defend two turns in a row.** Without this, the boss found out that hiding behind its shield every turn beats attacking when you hold a strong weapon.
- **Heals are limited**, and each unused heal is worth 60% of its value in the evaluation. That way the boss saves its heals until it's actually hurt instead of healing after every scratch.
- **Wins are scored as `WIN + depthLeft`**, so the AI prefers to win sooner and lose later.

### Sample results (`java -cp out rpg.Benchmark`)

Boss at full HP vs a Long Sword:

| depth | minimax nodes | alpha-beta nodes | saved |
|---|---|---|---|
| 4 | 45 | 28 | 38% |
| 6 | 267 | 95 | 64% |
| 8 | 1,602 | 285 | 82% |
| 9 | 3,899 | 447 | 89% |

The deeper the search, the bigger the saving.

## Project layout

```
src/rpg/
  Main.java, Game.java       window + game loop (60 fps, 320x240 scaled 3x)
  GameData.java              player stats/progress
  Weapon.java, EnemyType.java  game content (prices, damage, AI depth)
  Benchmark.java             console comparison for the paper
  ai/                        the algorithm (no graphics code in here)
  scenes/                    one class per screen
  ui/                        drawing helpers + pixel art
```

## Tweaking

- Enemy HP, damage, heals and **how far ahead the AI thinks** (`searchDepth`) are in `EnemyType.java`.
- Weapon prices and damage are in `Weapon.java`.
- The evaluation function is `BattleRules.evaluate()`.

All art is drawn in code. Nothing is taken from Undertale except the general style.
