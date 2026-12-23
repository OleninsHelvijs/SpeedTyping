# Speed Typing

A typing game written in Java (Swing). Type the character in the highlighted box and a stick figure sprints
along the track. There are 100 levels in 10 themed worlds, and the characters are picked at random every
time you play. Everything on screen (landscapes, the runner, buttons) is drawn in code, and every world has its
own background sound (wind, waves, birds, crickets, traffic, chimes) generated in code too: there are no picture or sound files.

| World | Practises | Look | World | Practises | Look |
|---|---|---|---|---|---|
| 1 | Home row (`asdfghjkl`) | Meadow | 6 | Letters, capitals and numbers | Sunset |
| 2 | Top row (`qwertyuiop`) | Beach | 7 | Punctuation (`, . / ; [ ] - =`) | City at night |
| 3 | Bottom row (`zxcvbnm`) | Forest | 8 | Shift + numbers (`! @ # $ % & * ( )`) | Mountains |
| 4 | Numbers | Desert | 9 | Symbols (`_ + { } : < > ? \|`) | Night |
| 5 | Capitals (Shift) | Snow | 10 | Everything | Space |

Each world has 10 levels. Level 1 of a world has 10 characters and each next level one more (up to 19).
At least 70% of the characters come from the world's own set; the rest are from earlier worlds.
Finish a level with no mistakes for 3 stars, up to 2 mistakes for 2 stars.

Good for new starters and students: the code is small, the levels are plain data, and a new look is one line in `Theme.java`.

## Play it on Windows without installing anything

1. Open the [Actions tab](https://github.com/OleninsHelvijs/SpeedTyping/actions/workflows/build.yml) and click the latest green run.
2. Under **Artifacts**, download **SpeedTyping-windows** (you need to be signed in to GitHub).
3. Unzip it and double-click `SpeedTyping\SpeedTyping.exe`. Java is included in the folder.

Windows SmartScreen may warn that the app is unrecognised (it is not signed): choose **More info > Run anyway**.

The game opens full screen and scales to any monitor. **F11** (or Alt+Enter) switches between full screen and a window.
**F9** turns the background sound on or off; the volume is in Options.

## Controls

| Where | Keys |
|---|---|
| Menus | Arrow keys or Tab to choose, Enter to press, Esc to go back. The mouse works too. |
| Level select | Arrows to pick a level, Page Up / Page Down or the mouse wheel to change world, Enter to play. |
| In a level | Type the highlighted character. Esc goes back to the levels. |
| After a level | Enter for the next level, R to retry, Esc for the levels. |

## Run from source

You need a Java JDK, version 17 or newer.

```bash
javac -d out src/*.java
java -cp out SpeedTyping
```

In Eclipse, import the project and run `SpeedTyping`.

## Difficulty

| Difficulty | Rules |
|---|---|
| Beginner | No lives and no time limit. |
| Advanced | 5 lives. A mistake costs a life; finishing a new level gives one back (up to 5). Losing all lives sends you back to the start of the world you are in. |
| Expert | 5 lives and none given back. A timer starts with your first key: 3 seconds a character on the first level of a world, down to 2.1 on the last (30 seconds on level 1). Running out of time costs a life. |

Points: +1 for each correct key, -1 for each mistake. Your total is the sum of your best score on each level,
so replaying a level can raise it but never counts twice. Progress, difficulty, full screen and sound settings are
saved after every change in `.speedtyping.properties` in your home folder.

## How the code is organised

| File | What it does |
|---|---|
| `SpeedTyping.java` | Starts the game. |
| `GameWindow.java` | The single window: full screen or window, scaling to the screen, the animation clock, keys and mouse. |
| `Scene.java` | Base class for a screen. Screens draw on a 1280 x 720 base that is scaled to fit. |
| `MenuScene`, `OptionsScene`, `LevelSelectScene` | The menus. |
| `LevelScene.java` | Plays any level: the track, the key tiles, the timer and the results. |
| `GameState.java` | The rules: lives, unlocking, scores, stars and saving. No drawing code. |
| `LevelDefinition.java` | The 10 worlds and which characters each one practises. **Edit this to change levels.** |
| `Theme.java` | The look of each world (colours, sky, hills, trees). **Edit this to add a new look.** |
| `Scenery.java` | Draws a theme's landscape, scrolling with parallax. |
| `Stickman.java` | The running stick figure. |
| `Ambience.java` | Makes each world's background sound, sample by sample. **Edit this to change the sounds.** |
| `Sound.java` | Plays the sound on its own thread and fades between worlds; stays silent if there is no sound device. |
| `Draw.java`, `Button.java` | Fonts, text, panels, hearts, stars and buttons. |
| `test/` | `GameStateTest` checks the rules, draws every theme and checks every world's sound level; `SmokeTest` plays all 100 levels in a real window and saves screenshots. |

Every push runs the tests and builds the game on GitHub Actions (`.github/workflows/build.yml`).
Screenshots of every screen, and 15-second recordings of every world's sound (`sounds/`), are attached to each run as the **screenshots** artifact.

## Contributing

This project is open source and welcomes help. Issues labelled **good first issue** are a good place to start.
Run `GameStateTest` before opening a pull request; if the build fails on a pull request, the error is posted as a comment.

Questions: oleninshelvijs@gmail.com

## License

GNU General Public License v3 (see `LICENSE`). You can download, use, change and share this software or any part
of it, as long as what you share is released under the same license.
