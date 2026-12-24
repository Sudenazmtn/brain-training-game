# Brain Training Game (Beyin Antrenmanı)

A brain training game with seven mini-games for memory, attention, focus, logic, planning, spatial thinking and navigation.
Built with Java Swing for the YZ 203 Visual Programming course at Erciyes University.

| Game | Skill | Idea |
|---|---|---|
| Renk Sırası (Color Sequence) | Memory | Repeat a growing sequence of flashing colors |
| Renk Tuzağı (Color Trap) | Attention | Two clues conflict (ink vs word, arrow vs word...); pick the right one |
| Sayı Avı (Number Hunt) | Focus | Click shuffled numbers in order as fast as you can |
| Kategori Kartları (Category Cards) | Logic | Draw cards and group them into the right categories |
| Şişe Bulmacası (Bottle Puzzle) | Planning | Pour colored liquids between bottles until every bottle has one color |
| Şekil Döndürme (Shape Rotation) | Spatial thinking | Is the shape the same as the example, only rotated, or its mirror image? |
| Gizli Labirent (Hidden Maze) | Navigation | Memorize the way out, then walk the maze with the walls hidden |

Each game has numbered levels (10 levels in Sayı Avı and Kategori Kartları, 15 in the others). A level is passed by reaching its goal, which unlocks the next level.
Beating the goal by more earns up to 3 stars. Progress is saved on the computer (`~/.brain-training/`)
and, for signed-in players, in the online database (see [Player profiles](#player-profiles-and-online-database)).

Before each level a short "how to play" card is shown, followed by a 3-2-1 countdown.
"Daily training" plays every game at its highest unlocked level and ends with a summary: score, stars, best score and new records.

### Levels

**Renk Sırası (Color Sequence)**: 15 levels. Each pad plays its own note (Do, Re, Mi, ...), so the game trains both visual and auditory memory.

| Levels | Pads | Goal | Extra rule |
|---|---|---|---|
| 1–3 | 4 | 4–6 rounds | — |
| 4–6 | 6 | 7–9 | — |
| 7–8 | 6 | 10–11 | Gets faster every round |
| 9–10 | 9 | 12–13 | Gets faster, repeat the sequence **backwards** |
| 11 | 6 | 7 | Pads **swap places** after the sequence is shown |
| 12–14 | 4–6 | 4–5 | **Sound only**: pads don't light up, the sequence is played as notes |
| 15 | 4 | 4 | Sound only + backwards |

Before a sound-only level, every pad's note is played once so the player can learn them.
If the computer has no sound device, sound-only levels fall back to lighting the pads.

**Sayı Avı (Number Hunt)**: 10 levels. Click the shuffled numbers in order, starting from 1. The clock starts with the first click; a wrong click adds 2 seconds.

| Levels | Numbers | Target time |
|---|---|---|
| 1–3 | 9 (3×3) | 15, 12, 10 s |
| 4–6 | 16 (4×4) | 18, 15, 12 s |
| 7–8 | 25 (5×5) | 35, 30 s |
| 9–10 | 36 (6×6) | 55, 48 s |

Stars: within 80% of the target time = 3, within 90% = 2, within the target = 1.

**Kategori Kartları (Category Cards)**: 10 levels. Draw a card from the deck and drag it to its group. A group card opens a new group; word cards go under their own group. Levels grow from 3 groups with 3 words to 4 groups with 7 words.

Drawing a card and dropping a card (even on a wrong group) are one move each.

Stars: fewest possible moves = 3, up to 2 extra moves = 2, more = 1.

**Renk Tuzağı (Color Trap)**: 15 levels. In 30 seconds, reach the goal with at least 80% accuracy.
Every round shows two pieces of information that conflict, and the player must focus on the right one.
The game has five modes:

| Mode | Example on screen | Correct answer |
|---|---|---|
| Color | the word "BLUE" written in red | the ink color (red) |
| Direction | an arrow pointing right with "LEFT" on it | where the arrow points (right) |
| Count | "3 3 3 3" | how many digits (4) |
| Position | "UP" written at the bottom of a frame | where the word is (down) |
| Size | a big "2" next to a small "8" | the bigger value (8) |

| Levels | Mode | Goal | Extra rule |
|---|---|---|---|
| 1–3 | Color (4 → 6 colors) | 12–17 | Fewer easy rounds each level; level 3 adds a 2 s penalty for wrong answers |
| 4–5 | Direction | 15–17 | Level 5 adds the penalty |
| 6–7 | Count | 13–15 | Level 7 adds the penalty |
| 8 | Position | 15 | Penalty |
| 9 | Size | 15 | Penalty |
| 10 | Color (6) | 19 | Buttons are **shuffled** every round |
| 11 | Direction | 16 | Some rounds **switch the rule**: "pick the WORD" |
| 12 | Position | 15 | **Flash**: each round is visible for only 0.7 s |
| 13 | Color (6) | 20 | Shuffled buttons + rule switch |
| 14 | **Mixed**: Color, Direction, Count | 15 | The mode changes every round |
| 15 | **All five modes** | 15 | Mixed + shuffled buttons + rule switch |

Adding a new mode means writing one `Challenge` subclass and using it in the level table.

**Şişe Bulmacası (Bottle Puzzle)**: 15 levels. Click a bottle, then click another bottle to pour. Liquid can only go into an empty bottle or onto the same color, and only if there is space. The level is done when every bottle holds a single color.

Every level is always the same puzzle (it is generated from the level number). A solver (A* search) checks that the puzzle can be solved and finds the shortest solution. Stars depend on how close the player gets to it.

Extra features:
- **Hint**: the solver finds the best next pour from the current state and shows it with an arrow (2 per level, costs 1 star).
- **Show solution**: the solver plays the whole level step by step (after watching, the level gives at most 1 star).
- **Symbols (color-blind mode)**: every color also gets a shape, so players who cannot tell colors apart can still play.
- **Planning stats**: at the end the game shows thinking time before the first move, total time, undos and hints, with short feedback. Similar puzzles (for example the Tower of London test) are used in psychology to measure planning.
- **Polish**: pour and bottle-complete sounds, drag and drop, and a pour animation where the bottle tilts over the target.

| Levels | Colors | Extra rule |
|---|---|---|
| 1–4 | 3–6 | — (learn the game) |
| 5 | 5 | **Move limit** |
| 6 | 7 | — |
| 7 | 5 | **Hidden layers**: only the top layer is visible, the rest show "?" |
| 8 | 4 | Only **one** empty bottle |
| 9 | 5 | **Taller bottles** (5 layers) |
| 10–14 | 6–9 | Mixes of hidden layers, taller bottles, move limit and fewer undos |
| 15 | 8 | Hidden layers + move limit + **no undo** |

**Şekil Döndürme (Shape Rotation)**: 15 levels. Within the level's time (20 s at level 1, up to 45 s), reach the goal with at least 80% accuracy.
Shapes are random polyominoes (squares joined at their edges, like Tetris pieces). Only shapes whose mirror image differs from every rotation are used, so "same or mirror" always has an answer.

| Levels | Squares | Angles | Time | Extra rule |
|---|---|---|---|---|
| 1 | 4 | **no rotation** | 20 s | Only "same or mirror"; every answer is explained |
| 2–3 | 4–5 | 90° steps | 25 s | Every answer is explained |
| 4 | 5 | 90° steps | 30 s | From here on, only wrong answers are explained |
| 5–7 | 5–6 | 45° → any angle | 30–35 s | Penalty from level 6 |
| 8 | 5 | 90° steps | 30 s | **Which one is the same?** (explained) |
| 9–11 | 6–7 | 45° / any | 35–40 s | Rotated example, three options |
| 12–14 | 6–8 | any angle | 40–45 s | **Flash** (1.5 s), rotated example, three options |
| 15 | 8 | any angle | 45 s | Everything together |

**Explanation:** after an answer, the correct shape slowly turns to the example's angle and the example's outline is drawn on top of it. If it is the same shape it fits exactly; if it is the mirror image it does not fit. The clock is paused during the explanation.

At the end the game compares answer times for small (≤ 60°) and large (≥ 120°) rotations. This is the Shepard–Metzler finding: people really rotate the shape in their mind, so bigger angles take longer.

**Gizli Labirent (Hidden Maze)**: 15 levels. First the maze and the way out are shown for a few seconds. Then the walls disappear and the player walks out with the arrow keys (or W A S D, or the on-screen arrows). In the first levels the walls stay visible. Bumping into a wall costs a life and shows that wall in red. Mazes are generated with a randomized depth-first search, so there is exactly one way between any two cells.

| Levels | Size | Preview | Extra rule |
|---|---|---|---|
| 1 | 4×4 | Walls + path, **no time limit** | Walls stay visible while walking; at most 3 turns |
| 2–3 | 4×4, 5×5 | Walls + path, no time limit | Only the walls of visited cells are visible |
| 4 | 5×5 | Walls + path, 10 s | Same |
| 5–6 | 4×4, 5×5 | Walls + path, 10 s | **Walls are hidden** while walking |
| 7 | 5×5 | Walls + path | Collect a **star** before the exit |
| 8 | 5×5 | **Walls only**: find the way yourself | — |
| 9 | 6×6 | Walls + path | Walls hidden |
| 10 | 5×5 | The path is **drawn once**, step by step | Walls hidden |
| 11 | 5×5 | Walls + path | **Left and right keys are swapped** |
| 12 | 5×5 | Walls + path | While walking, the maze is shown **rotated** |
| 13–14 | 6×6 | Walls + path / walls only | Star; walls hidden |
| 15 | 7×7 | Walls + path | Two stars + rotated maze, walls hidden |

Mazes are generated until the way has few enough turns for the level, so early levels are easy to remember.

Stars: no errors = 3, one error = 2, more = 1. A bump is an error and costs a life. In levels where walls are visible, taking a wrong way is also an error, but it does not cost a life.

**Hint (H):** if the player forgets the way, the walls come back for a few seconds and the way **from the current cell** to the exit (through the stars that are left) is drawn step by step. Walking is paused during the hint. Hints per level: 3 in levels 1–6, 2 in levels 7–12, 3 in levels 13–15. With a hint the level gives at most 2 stars.

Level settings live in each game's `LevelSettings` class; changing the balance or adding levels only touches that file.

## Controls

| Key | Action |
|---|---|
| Enter | Start the level / go to the next level from the result card |
| 1–9 | Pick a pad (Renk Sırası) or an answer (Renk Tuzağı) |
| Arrow keys | Answer in Direction, Position and Size modes (Renk Tuzağı) |
| U / Ctrl+Z | Undo a pour (Şişe Bulmacası) |
| R | Restart the level (Şişe Bulmacası) |
| H | Hint (Şişe Bulmacası, Gizli Labirent) |
| C | Symbols / color-blind mode (Şişe Bulmacası) |
| M | Sound on/off (Renk Sırası, Şişe Bulmacası) |
| ← / → | Same / Mirror (Şekil Döndürme) |
| Arrow keys / W A S D | Walk (Gizli Labirent) |
| Space | Done memorizing, start walking / close the hint (Gizli Labirent) |
| Esc | Go back (asks for confirmation during a game) |

## Player profiles and online database

When the game starts, the player signs in with a **name and a password**, creates a new profile
(name, password of at least 6 characters, color), or plays as a **guest**.

- Every finished level is saved online: game, level, score, stars, time played and date.
- **Statistics** screen: total stars, number of levels played, total time, progress per game, last plays.
- **Leaderboard**: all players, for all games or one game. Ranked by the sum of the best stars of each level,
  then by the highest level passed, then by the shorter total time.
- Stars and unlocked levels follow the player: signing in on another computer brings them back.
- Guests have no account; their progress stays only on that computer / browser.

The database is [Supabase](https://supabase.com) (PostgreSQL). The schema is in [`database/schema.sql`](database/schema.sql):

| Table | Contents |
|---|---|
| `players` | name, password (hashed with bcrypt), color |
| `sessions` | sign-in tokens |
| `plays` | one row per finished level: game, level, score, stars, duration, date |

The tables are in a private schema. The game cannot read or write them directly; it can only call
database functions (`register_player`, `login_player`, `record_play`, `get_progress`, `get_player_stats`,
`get_recent_plays`, `get_leaderboard`). These functions check the session token, so nobody can save
a score in another player's name. After 5 wrong passwords a profile is locked for 5 minutes.
Error messages say exactly what is wrong: no profile with this name, wrong password (with tries left),
name already taken, password too short, passwords do not match.

The game calls the functions over HTTPS (`braintraining.data.CloudApi`); in the browser CheerpJ sends the
same request with the browser's `fetch`.

## Play online

**https://sudenazmtn.github.io/brain-training-game/**

The web version runs the same Java Swing game in the browser with [CheerpJ](https://cheerpj.com),
a Java runtime for the browser (Built with CheerpJ). The page and the JAR live in the `docs/` folder,
which GitHub Pages serves. Guest progress is saved in the browser.

To update the web version after changing the code, rebuild the JAR (compiled for Java 17) and commit `docs/`:

```
powershell -ExecutionPolicy Bypass -File build-web.ps1
```

## Running

Requires JDK 17 or newer. Open the project in IntelliJ IDEA and run `braintraining.Main`.

From the command line:

```
javac -encoding UTF-8 -d out $(find src -name "*.java")
cp -r src/braintraining/ui/fonts out/braintraining/ui/
java -cp out braintraining.Main
```

## Project structure

```
src/braintraining/
├── Main.java                  entry point, builds the list of games
├── core/
│   ├── BrainGame.java         interface every game implements
│   ├── ProgressStore.java     saves stars per level to a file
│   ├── ScoreBoard.java        saves the best score per level to a file
│   ├── Stars.java             shared rule: score vs. goal → 0-3 stars
│   └── TonePlayer.java        generates and plays notes (no sound files needed)
├── ui/
│   ├── MainFrame.java         window, screen switching, daily training flow
│   ├── MenuPanel.java         main menu with progress per game
│   ├── LevelSelectPanel.java  level map (stars and locks)
│   ├── GameScreen.java        intro card, countdown, game, result card
│   ├── StarIcon.java          draws stars
│   ├── Toolbar.java           top bar with the back button
│   ├── ProfilePanel.java      sign in, new profile or guest
│   ├── StatsPanel.java        player statistics
│   ├── LeaderboardPanel.java  leaderboard for all players
│   ├── Background.java        runs network calls without freezing the window
│   ├── ResultPanel.java       summary at the end of daily training
│   ├── DrawUtils.java         shared drawing helpers
│   ├── SwingUtils.java        shared timer and key binding helpers
│   ├── Widgets.java           shared labels and small panels
│   ├── RoundedPanel.java      white card with rounded corners
│   ├── ModernButtonUI.java    look of every button (rounded, flat)
│   ├── Theme.java             shared colors and fonts
│   └── fonts/                 Manrope and Inter (SIL Open Font License)
├── data/
│   ├── CloudApi.java          HTTPS calls to the database functions
│   ├── Account.java           sign in / out, save results, stats, leaderboard
│   ├── Records.java           Player, GameStat, Play, LeaderboardEntry
│   ├── Json.java              small JSON reader and writer
│   └── CloudException.java    error with a message for the player
└── games/
    ├── numberhunt/
    │   ├── NumberHuntGame.java
    │   └── LevelSettings.java
    ├── categorycards/
    │   ├── CategoryCardsGame.java
    │   └── LevelSettings.java
    ├── colorsequence/
    │   ├── ColorSequenceGame.java
    │   └── LevelSettings.java
    ├── colorword/
    │   ├── ColorWordGame.java
    │   ├── Challenge.java     one class per mode: Color, Direction, Count, Position, Size
    │   └── LevelSettings.java
    ├── watersort/
    │   ├── WaterSortGame.java
    │   ├── Puzzle.java        bottles and pouring rules
    │   ├── PuzzleSolver.java  A* search for the shortest solution
    │   ├── BottlePainter.java drawing
    │   └── LevelSettings.java
    ├── rotation/
    │   ├── MentalRotationGame.java
    │   ├── Shape.java         random mirror-different polyominoes
    │   └── LevelSettings.java
    └── maze/
        ├── MazeMemoryGame.java
        ├── Maze.java          maze generation (DFS) and paths (BFS)
        └── LevelSettings.java
```

### Adding a game

1. Create a class that implements `BrainGame`.
2. Use the level number in `start(int level)` to set up the game. Keep the numbers of each level in a small `LevelSettings` record, like the other games do.
3. Override `getStars()` (for example with `Stars.forScore(score, goal)`) and `getLevelGoal(level)`.
4. Add it to the `games` array in `Main.java`.

## Team

- Sudenaz Metin
- Merve Yaman
