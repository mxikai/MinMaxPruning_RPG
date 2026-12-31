# 🐾 Purrvolution

<p align="center">
  <img src="assets/sprites/00_Player_Catalyst.png" width="90">
  <img src="assets/sprites/00_Player_Swordscat.png" width="90">
  <img src="assets/sprites/00_Player_Tank.png" width="90">
  <img src="assets/sprites/00_Player_Healer.png" width="90">
</p>

<p align="center">
  <b>A pixel-art RPG powered by Minimax and Alpha-Beta Pruning.</b><br>
  Recruit cats. Liberate cities. Overthrow the king.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-11%2B-orange">
  <img src="https://img.shields.io/badge/GUI-Java%20Swing-blue">
  <img src="https://img.shields.io/badge/AI-Minimax-purple">
  <img src="https://img.shields.io/badge/Optimization-Alpha--Beta%20Pruning-green">
</p>

## 📖 About the Game

Purrvolution is a turn-based, pixel-art role-playing game developed in Java using Swing.

In a kingdom ruled by the corrupt King Larry, ordinary cats struggle under excessive taxation, poverty, and oppression. Beginning in the Port of Purr, the player sets out to recruit allies, defeat royal officials, liberate cities, and reclaim the kingdom.

The game features party-based combat, recruitable characters, character progression, exploration, and AI-controlled enemies that make strategic decisions using the Minimax algorithm with Alpha-Beta Pruning.

Purrvolution is a reimagining of my original high school text-based Java RPG, developed as an Artificial Intelligence project for CSC171.

## ✨ Features

- Turn-based party battles with up to 4v4 combat
- Intelligent enemies using Minimax with Alpha-Beta Pruning
- 28 recruitable cats with different classes and traits
- Four playable character classes
- Seven cities and ten connecting routes
- Six regional bosses and a final boss
- Character leveling and weapon upgrades
- Shops, inns, blacksmiths, and training grounds
- Party management and character swapping
- Wild encounters and recruitment through MERCY
- Interactive attack timing mechanics
- Save, resume, and reset functionality
- Real-time AI node count comparisons
- Console-based AI benchmarking

## 🚀 Installation and Setup

### Quick Start (Windows)

1. Download and extract the repository.
2. Ensure JDK 11 or newer is installed.
3. Double-click `run.bat`.
4. Wait for the game to compile and launch automatically.

No IDE or manual compilation is required.

### Requirements

- Java Development Kit (JDK) 11 or higher
- Git (optional)
- Any Java-compatible IDE or terminal

The game uses Java's built-in Swing and AWT libraries. No external dependencies are required.

### 1. Clone the repository

```bash
git clone https://github.com/mxikai/MinMaxPruning_RPG.git
cd MinMaxPruning_RPG
```

Alternatively, download the repository as a ZIP file and extract it.

### 2. Compile and run

Open a terminal in the project's root directory.

#### Windows (PowerShell)

```powershell
$sources = (Get-ChildItem -Recurse -Path src -Filter *.java).FullName
javac -encoding UTF-8 -d out @sources
java -cp out rpg.Main
```

#### macOS / Linux

```bash
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out rpg.Main
```

### Running through VS Code

1. Install the Extension Pack for Java.
2. Open the project folder in VS Code.
3. Navigate to `src/rpg/Main.java`.
4. Click **Run** above the `main()` method.

Make sure the project root is the working directory so the game can locate its assets.

## 🎮 Controls

| Key | Action |
|---|---|
| Arrow Keys / WASD | Move and navigate menus |
| Z / Enter / Space | Confirm, interact, advance dialogue |
| X / Esc | Cancel or return |
| X / Esc (Overworld) | Open party management |
| M | Open or close the world map |
| P | Open the pause and save menu |
| B (Party Menu) | Give Bread to a selected cat |
| Z (Party Menu) | Select and swap cats |
| Z (FIGHT) | Stop the attack timing bar |

## 🐱 Character Classes

Players can choose from four classes, each with distinct base statistics, abilities, and strategic roles.

| Class | HP | ATK | DEF | SPD | Skill |
|---|---:|---:|---:|---:|---|
| Catalyst | 70 | 16 | 6 | 10 | Spell |
| Swordscat | 80 | 13 | 8 | 16 | Backstab |
| Tank | 130 | 9 | 18 | 6 | Taunt |
| Healer | 90 | 10 | 10 | 11 | Heal |

*These are the base statistics at Level 1, before traits and upgrades are applied.*

### Class Abilities

| Class | Ability | Description |
|---|---|---|
| Catalyst | Spell | Deals magical damage that ignores defense. |
| Swordscat | Backstab | Deals increased damage against weakened enemies. |
| Tank | Taunt | Draws enemy attacks and damages all opponents. |
| Healer | Heal | Restores HP to an injured ally or themselves. |

### Class Advantage System

Certain classes deal additional damage against others.

- **Catalyst** is strong against Tank.
- **Tank** is strong against Swordscat.
- **Swordscat** is strong against Catalyst.
- **Healer** operates outside the class advantage cycle.

### Character Traits

Recruitable cats may possess unique traits that influence their combat performance.

- Sturdy
- Swift
- Fierce
- Guarded
- Focused
- Lucky
- Scrappy

## ⚔️ Battle System

Combat follows a turn-based system where characters act according to their Speed statistic. Faster characters act first, regardless of which party they belong to.

Each player-controlled turn provides four main commands.

| Command | Description |
|---|---|
| **FIGHT** | Perform a physical attack using a timing-based damage mechanic. |
| **ACT** | Use a class skill, defend, or inspect an opponent. |
| **ITEM** | Consume Bread to restore HP. |
| **MERCY** | Spare weakened enemies or flee from eligible encounters. |

Stopping the attack marker near the center increases physical attack damage.

Non-boss enemies can be spared when their HP reaches 25% or below. Some spared enemies may join the player's party.

## 🗺️ World and Progression

<p align="center">
  <img src="assets/maps/world.png" width="650" alt="Purrvolution World Map">
</p>

The kingdom consists of seven major cities connected by ten routes. Progression is controlled through boss encounters and guarded entrances.

| City | Boss | Boss Level |
|---|---|---:|
| Port of Purr | Warden Barnacle | 6 |
| BatCat Cave | Foreman Fang | 10 |
| South Trondia | Sheriff Scowl | 15 |
| Republic of Choco | Commander Ironclaw | 20 |
| North Trondia | Mayor Goldwhisker | 25 |
| Toastland | Duchess Brioche | 30 |
| CatPital | King Larry | 35 |

Players must defeat all six regional bosses before entering the royal palace and challenging King Larry.

### Buildings and Services

| Building | Function |
|---|---|
| Inn | Restore HP and stamina, revive fallen cats, and set a respawn point. |
| Shop | Purchase Bread and instant EXP Potions. |
| Blacksmith | Upgrade the weapons of active party members. |
| Training Ground | Participate in sparring matches and change the player's class. |

### Party Management

The active party can contain up to four cats. Additional recruits are placed on the bench.

Players can rearrange their party, swap active and benched cats, inspect character statistics, and give Bread to injured cats outside combat.

## 💾 Saving and Loading

Press **P** while exploring the map to access the pause menu.

| Option | Function |
|---|---|
| Resume | Continue the current campaign. |
| Save | Store the current game progress. |
| Reset | Erase saved progress and begin a new campaign. |
| Quit | Close the game. |

Save data is stored locally in the user's home directory.

**Windows**

```text
%USERPROFILE%\.purrvolution\save.properties
```

**macOS / Linux**

```text
~/.purrvolution/save.properties
```

Remember to save before quitting the game.

---

## 🧠 Artificial Intelligence

The primary objective of this project is to implement and evaluate adversarial search algorithms in a turn-based, party-based RPG environment.

Purrvolution uses two search algorithms.

- Minimax
- Minimax with Alpha-Beta Pruning

Both algorithms operate on the same battle state, legal actions, evaluation function, and search depth.

### Minimax

Minimax explores possible sequences of actions by simulating the decisions of both opposing parties.

- The **maximizing side** represents the enemy party.
- The **minimizing side** represents the player's party.

The algorithm assumes that both sides attempt to make optimal decisions.

### Alpha-Beta Pruning

Alpha-Beta Pruning improves the computational efficiency of Minimax by eliminating branches that cannot influence the final decision.

It maintains two bounds throughout the search.

- **Alpha (α)** represents the best score currently guaranteed to the maximizing side.
- **Beta (β)** represents the best score currently guaranteed to the minimizing side.

A branch is pruned when:

```text
α ≥ β
```

During gameplay, Alpha-Beta Pruning determines the enemy's action. Standard Minimax runs in the background on the same battle state to provide a comparison of explored nodes.

### Game State Representation

The AI considers information including:

- Current HP of all combatants
- Living and defeated characters
- Character classes and statistics
- Turn order
- Available healing items
- Defensive states
- Taunt effects
- Boss-specific abilities and status effects
- Available legal actions

### Evaluation Function

The evaluation function estimates how favorable a battle state is from the enemy party's perspective.

It considers remaining HP percentages, surviving combatants, class-specific weights, boss importance, and the player's remaining healing items.

| Class | AI Evaluation Weight |
|---|---:|
| Catalyst | 1.2 |
| Swordscat | 1.0 |
| Tank | 0.8 |
| Healer | 1.4 |

These weights are manually assigned heuristic values that represent the intended strategic importance of each class.

Bosses receive twice their corresponding class weight.

The evaluation function also prioritizes faster victories and delays unavoidable defeats through depth-adjusted terminal scores.

## 📊 AI Benchmarking

The project includes a console-based benchmarking system that compares standard Minimax and Alpha-Beta Pruning using the same initial 4v4 battle state.

### Running the benchmark

After compiling the project, execute:

```bash
java -Xmx512m -cp out rpg.party.PartyBenchmark 8
```

The numerical argument specifies the maximum search depth.

The benchmark reports:

- Search depth
- Minimax nodes explored
- Alpha-Beta nodes explored
- Percentage of nodes saved
- Selected action
- Execution time
- Decision and evaluation score mismatches, if any

### Sample Benchmark Results

The following results were obtained from the predefined Port of Purr boss battle against Warden Barnacle and three Royal Guards.

| Depth | Minimax Nodes | Alpha-Beta Nodes | Nodes Saved |
|---:|---:|---:|---:|
| 1 | 10 | 10 | 0.0% |
| 2 | 91 | 91 | 0.0% |
| 3 | 948 | 181 | 80.9% |
| 4 | 7,737 | 346 | 95.5% |
| 5 | 49,750 | 992 | 98.0% |
| 6 | 501,759 | 3,011 | 99.4% |
| 7 | 4,568,272 | 12,084 | 99.7% |
| 8 | 37,572,462 | 36,975 | 99.9% |

*Benchmark conducted using commit `b9125d0`.*

The percentage of nodes saved is calculated using:

```text
Nodes Saved (%) = ((Minimax Nodes - Alpha-Beta Nodes)
                   / Minimax Nodes) × 100
```

At search depth 8, Alpha-Beta Pruning reduced the number of explored nodes from 37,572,462 to 36,975.

Both algorithms returned the same selected action and evaluation score across all eight tested depths.

These results demonstrate the computational benefits of Alpha-Beta Pruning for the tested battle configuration. Actual pruning efficiency varies depending on the battle state, search depth, and action ordering.

### AI Demonstration

The title screen includes two additional demonstration modes.

- **Test Battle** — Launches a predefined 4v4 boss encounter with real-time AI statistics.
- **AI Lab** — Demonstrates Minimax and Alpha-Beta Pruning using the original 1v1 battle prototype.

The party-based benchmark should be used when evaluating the current 4v4 combat system.

## 📁 Project Structure

```text
MinMaxPruning_RPG/
│
├── assets/
│   ├── data/                 Character and boss configurations
│   ├── fonts/                Pixel fonts
│   ├── maps/                 Cities, routes and world map
│   └── sprites/              Character and NPC sprites
│
├── src/
│   └── rpg/
│       ├── Main.java         Application entry point
│       ├── Game.java         Game loop and rendering
│       ├── GameData.java     General game data
│       │
│       ├── ai/               Original 1v1 AI implementation
│       │
│       ├── party/
│       │   ├── Action.java
│       │   ├── Cat.java
│       │   ├── CatClass.java
│       │   ├── Trait.java
│       │   ├── PartyState.java
│       │   ├── PartyRules.java
│       │   ├── PartyMinimax.java
│       │   ├── PartyAlphaBeta.java
│       │   ├── PartyResult.java
│       │   └── PartyBenchmark.java
│       │
│       ├── scenes/           Gameplay screens and interactions
│       ├── ui/               User interface and rendering helpers
│       └── world/            Maps, party management and save data
│
├── docs/
├── run.bat
├── run.sh
└── README.md
```

## 🔍 Key AI Implementation Files

| File | Responsibility |
|---|---|
| [PartyState.java](src/rpg/party/PartyState.java) | Battle state representation |
| [PartyRules.java](src/rpg/party/PartyRules.java) | Legal actions, damage calculations and evaluation function |
| [PartyMinimax.java](src/rpg/party/PartyMinimax.java) | Standard Minimax implementation |
| [PartyAlphaBeta.java](src/rpg/party/PartyAlphaBeta.java) | Alpha-Beta Pruning implementation |
| [PartyResult.java](src/rpg/party/PartyResult.java) | Search results and performance metrics |
| [PartyBenchmark.java](src/rpg/party/PartyBenchmark.java) | Algorithm comparison and battle simulations |
| [PartyBattleScene.java](src/rpg/scenes/PartyBattleScene.java) | Integration of AI into gameplay |

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Java 11+ | Core programming language |
| Java Swing | Graphical user interface |
| Java AWT | Graphics rendering and keyboard input |
| Minimax | Adversarial decision-making |
| Alpha-Beta Pruning | Search optimization |
| Java Properties | Save file management |
| Git and GitHub | Version control |

## 🎨 Inspirations and Assets

- Undertale-inspired combat interface and attack timing mechanics
- Classic pixel-art RPG exploration
- Cat memes and internet cat culture
- [Pixelify Sans](https://github.com/eifetx/Pixelify-Sans) for the game's pixel typography

## 👩‍💻 Author

**Kate Mikaela R. Dagohoy**

CSC171 — Artificial Intelligence

Mindanao State University – Iligan Institute of Technology

GitHub: [@mxikai](https://github.com/mxikai)

---

<p align="center">
  <img src="assets/sprites/npc1_Larry.png" width="100">
  <br>
  <b>Every kingdom has its king. Every king has his downfall.</b>
</p>