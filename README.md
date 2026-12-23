# Speed Typing

A typing game written in Java (Swing). Type the characters shown on screen, from left to right, to move the
running stick figure across 10 levels. The characters are picked at random every time you play a level.

| Level | Practises | Level | Practises |
|---|---|---|---|
| 1 | Home row (`asdfghjkl`) | 6 | Letters, capitals and numbers mixed |
| 2 | Top row (`qwertyuiop`) | 7 | Punctuation (`, . / ; [ ] - =`) |
| 3 | Bottom row (`zxcvbnm`) | 8 | Shift + numbers (`! @ # $ % & * ( )`) |
| 4 | Numbers | 9 | Symbols (`_ + { } : < > ? \|`) |
| 5 | Capitals (Shift) | 10 | Everything |

Each level uses 7 characters it practises and 3 from earlier levels (levels 1, 6 and 10 use only their own set). Good for new starters and students: the code is small and the levels are plain data.

## Play it on Windows without installing anything

1. Open the [Actions tab](https://github.com/OleninsHelvijs/SpeedTyping/actions/workflows/build.yml) and click the latest green run.
2. Under **Artifacts**, download **SpeedTyping-windows** (you need to be signed in to GitHub).
3. Unzip it and double-click `SpeedTyping\SpeedTyping.exe`. Java is included in the folder.

Windows SmartScreen may warn that the app is unrecognised (it is not signed): choose **More info > Run anyway**.

## Run from source

You need a Java JDK, version 17 or newer.

```bash
javac -d out src/*.java
cp Launcher_BG/* out/          # Windows: copy Launcher_BG\* out\
java -cp out SpeedTyping
```

In Eclipse, import the project and run `SpeedTyping` (`src` and `Launcher_BG` are already set up as source folders).

## Difficulty

| Difficulty | Rules |
|---|---|
| Beginner | No lives and no time limit. |
| Advanced | 5 lives. A mistake costs a life; finishing a new level gives one back (up to 5). Losing all lives locks the levels again. |
| Expert | 5 lives for the whole game, no lives given back, 30 seconds per level once you start typing. |

Points: +1 for each correct key, -1 for each mistake. Your total is the sum of your best score on each level,
so replaying a level can raise it but never counts twice. The chosen difficulty is saved in
`.speedtyping.properties` in your home folder.

## How the code is organised

| File | What it does |
|---|---|
| `SpeedTyping.java` | Starts the game. |
| `GameWindow.java` | The single window; swaps screens and sends every key press to the current screen. |
| `GameState.java` | The rules: lives, unlocking, scores, saved settings. No UI code. |
| `LevelDefinition.java` | The 10 levels: background picture and which characters each one practises. **Edit this to change levels.** |
| `LevelPanel.java` | One class that plays any level. |
| `StickmanRunner.java` | The animated running stick figure, drawn in code. |
| `MenuPanel`, `OptionsPanel`, `LevelSelectPanel` | The other screens. |
| `test/` | `GameStateTest` checks the rules; `SmokeTest` plays every level in a real window. |

Every push runs the tests and builds the game on GitHub Actions (`.github/workflows/build.yml`).

## Contributing

This project is open source and welcomes help. Issues labelled **good first issue** are a good place to start.
Run `GameStateTest` before opening a pull request; if the build fails on a pull request, the error is posted as a comment.

Questions: oleninshelvijs@gmail.com

## License

GNU General Public License v3 (see `LICENSE`). You can download, use, change and share this software or any part
of it, as long as what you share is released under the same license.
