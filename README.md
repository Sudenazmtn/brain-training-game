# Brain Training Game (Beyin Antrenmanı)

A brain training game with four mini-games for memory, attention, focus and logic.
Built with Java Swing for the YZ 203 Visual Programming course at Erciyes University.

| Game | Skill | Idea |
|---|---|---|
| Renk Sırası (Color Sequence) | Memory | Repeat a growing sequence of flashing colors |
| Renk mi Kelime mi? (Color or Word?) | Attention | Pick the ink color, not the written word |
| Sayı Avı (Number Hunt) | Focus | Click shuffled numbers in order as fast as you can |
| Kategori Kartları (Category Cards) | Logic | Draw cards and group them into the right categories |

Each game has three difficulty levels: Kolay (easy), Orta (medium), Zor (hard).

Before each game a short "how to play" card is shown, followed by a 3-2-1 countdown.

## Controls

| Key | Action |
|---|---|
| Enter | Start the game from the instructions card |
| 1, 2, 3, 4 | Pick a pad (Renk Sırası) or an answer (Renk mi Kelime mi?) |
| Esc | Back to the menu (asks for confirmation during a game) |

## Running

Requires JDK 17 or newer. Open the project in IntelliJ IDEA and run `braintraining.Main`.

From the command line:

```
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out braintraining.Main
```

## Project structure

```
src/braintraining/
├── Main.java                  entry point, builds the list of games
├── core/
│   ├── BrainGame.java         interface every game implements
│   └── Difficulty.java        EASY / MEDIUM / HARD
├── ui/
│   ├── MainFrame.java         window, screen switching, daily training flow
│   ├── MenuPanel.java         main menu
│   ├── GameScreen.java        toolbar + game view
│   └── Theme.java             shared colors and fonts
└── games/
    ├── ComingSoonGame.java    placeholder for games still in progress
    ├── colorsequence/
    │   └── ColorSequenceGame.java
    └── colorword/
        ├── ColorWordGame.java
        └── InkColor.java
```

### Adding a game

1. Create a class that implements `BrainGame`.
2. Replace the matching `ComingSoonGame` entry in `Main.java`.

## Team

- Sudenaz Metin
- Merve Yaman
