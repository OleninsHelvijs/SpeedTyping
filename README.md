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

The last level of every world is a **boss level**: instead of a timer, something chases you (a boulder, a wave,
a sandstorm, a snowball, a storm cloud or a UFO) and you have to type fast enough to stay ahead of it.

More to play with:

- **Keyboard layouts and languages** (Options): English (QWERTY), Latvian (QWERTY, with ā č ē ģ ī ķ ļ ņ š ū ž in world 6),
  German (QWERTZ, with ä ö ü ß) and French (AZERTY, with é è à ç ù). The rows, the Shift and AltGr hints and the
  letters follow the layout. Set the same layout in Windows.
- **Weak-key coach** (on by default): the game remembers how fast and how accurately you type every character and puts
  more of your weak ones into the random levels.
- **Ghost race**: a see-through runner replays your fastest run on the level you are playing.
- **Streaks**: right keys in a row carry on from level to level; a hot streak sets the runner's trail on fire.
- **Stats**: speed over your latest levels, accuracy, best streak and a keyboard heat map of your strong and weak keys.
- **Trophies**: 18 to win, from "Clean run" to "Untouchable".
- **Wardrobe**: stars unlock colours, hats, scarves, capes, a jetpack and wings for the runner.
- **Sound effects**: key ticks, a thud for mistakes, jingles and the chaser's heartbeat, all made in code.
- **Accessibility** (Options): high contrast (blue and orange instead of green and red, solid panels) and large or
  extra-large character tiles.

Good for new starters and students: the code is small, the levels are plain data, and a new look is one line in `Theme.java`.

## Play it on Windows without installing anything

1. Open the [latest release](https://github.com/OleninsHelvijs/SpeedTyping/releases/latest) and download **SpeedTyping-windows.zip**.
2. Unzip it and double-click `SpeedTyping\SpeedTyping.exe`. Java is included in the folder.

To try a version that is not released yet: open the [Actions tab](https://github.com/OleninsHelvijs/SpeedTyping/actions/workflows/build.yml),
click the latest green run and download **SpeedTyping-windows** under **Artifacts** (you need to be signed in to GitHub).

To publish a release: **Actions > Release > Run workflow**, type a version number (for example `1.0.0`) and run it.
The Windows zip and the jar are attached to the new release a few minutes later.

Windows SmartScreen may warn that the app is unrecognised (it is not signed): choose **More info > Run anyway**.

The game opens full screen and scales to any monitor. **F11** (or Alt+Enter) switches between full screen and a window.
**F9** turns all sound on or off; the volume, background sound and effects are in Options.

## Controls

| Where | Keys |
|---|---|
| Menus | Arrow keys or Tab to choose, Enter to press, Esc to go back. The mouse works too. |
| Wardrobe | Up and Down pick a row, Left and Right try items on. |
| Level select | Arrows to pick a level, Page Up / Page Down or the mouse wheel to change world, Enter to play. |
| In a level | Type the highlighted character. Press Esc or switch windows to pause. |
| Paused | Esc to resume. Use the arrow keys and Enter or click a button to resume, restart or go back to level select. |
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
| Beginner | No lives and no time limit. Chasers on boss levels are slow. |
| Advanced | 5 lives. A mistake costs a life; finishing a new level gives one back (up to 5). Losing all lives sends you back to the start of the world you are in. |
| Expert | 5 lives and none given back. A timer starts with your first key: 3 seconds a character on the first level of a world, down to 2.1 on the last (30 seconds on level 1). Running out of time costs a life. Boss levels have a fast chaser instead of the timer. |

Points: +1 for each correct key, -1 for each mistake. Your total is the sum of your best score on each level,
so replaying a level can raise it but never counts twice. Progress, settings, trophies, the outfit, ghosts and key
statistics are saved in `.speedtyping.properties` in your home folder.

## How the code is organised

| File | What it does |
|---|---|
| `SpeedTyping.java` | Starts the game. |
| `GameWindow.java` | The single window: full screen or window, scaling to the screen, the animation clock, keys and mouse. |
| `Scene.java` | Base class for a screen. Screens draw on a 1280 x 720 base that is scaled to fit. |
| `MenuScene`, `OptionsScene`, `LevelSelectScene` | The menus. |
| `StatsScene`, `TrophiesScene`, `WardrobeScene` | Stats and heat map, trophies, and dressing the runner. |
| `LevelScene.java` | Plays any level: the track, the key tiles, timer or chaser, ghost, streak, effects and the results. |
| `GameState.java` | The rules: lives, unlocking, scores, stars, trophies, outfit, ghosts and saving. No drawing code. |
| `LevelDefinition.java` | The 100 levels, boss levels and the coach's random picks. |
| `Layout.java` | Keyboard layouts and the 10 worlds for each. **Edit this to change levels or add a layout.** |
| `KeyStats.java` | How fast and how accurately you type each character (for the coach and the heat map). |
| `Achievement.java`, `Outfit.java` | The trophies, and the wardrobe items with their star prices. |
| `Chaser.java` | The things that chase you on boss levels. |
| `Theme.java` | The look of each world (colours, sky, hills, trees). **Edit this to add a new look.** |
| `Scenery.java` | Draws a theme's landscape, scrolling with parallax. |
| `Stickman.java` | The stick figure: running, stumbling, cheering, tired and defeated, in any outfit. |
| `Ambience.java` | Makes each world's background sound, sample by sample. **Edit this to change the sounds.** |
| `Sfx.java` | The sound effects, made in code. |
| `Sound.java` | Plays the background sound and effects on their own thread and fades between worlds; stays silent if there is no sound device. |
| `Draw.java`, `Button.java` | Fonts, text, panels, hearts, stars and buttons. |
| `test/` | `GameStateTest` checks the rules, layouts, coach, saving, drawing and every sound; `SmokeTest` plays all 100 levels and every screen in a real window and saves screenshots. |

Every push runs the tests and builds the game on GitHub Actions (`.github/workflows/build.yml`);
`.github/workflows/release.yml` publishes a release.
Screenshots of every screen, and 15-second recordings of every world's sound (`sounds/`), are attached to each run as the **screenshots** artifact.

## Contributing

This project is open source and welcomes help. Issues labelled **good first issue** are a good place to start.
Run `GameStateTest` before opening a pull request; if the build fails on a pull request, the error is posted as a comment.

See [CONTRIBUTING.md](CONTRIBUTING.md) for how to set up your copy, run the tests, and open a pull request.

Questions: oleninshelvijs@gmail.com

## License

GNU General Public License v3 (see `LICENSE`). You can download, use, change and share this software or any part
of it, as long as what you share is released under the same license.
