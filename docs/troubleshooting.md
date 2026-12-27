# Troubleshooting

Use this guide when SpeedTyping does not start, keys are not registered as expected, or results look wrong.

## The game does not start

- Confirm JDK 17 or newer is installed if you run the game from source.
- If you use the Windows release, extract the whole zip before starting the launcher, rather than running it from inside the archive.
- If Windows SmartScreen warns about the launcher, check that you downloaded it from the official releases page before choosing to run it.
- Copy the exact error message and note your operating system and Java version.

## Keys do not register or the wrong characters appear

- Click inside the game window so it has keyboard focus.
- Check that the selected keyboard layout in the game matches your physical keyboard.
- Turn off caps lock and check whether your system layout changed.
- Try a different layout in the game if punctuation or accented characters are wrong.

## Fullscreen or window size problems

- Press F11 to toggle fullscreen, as described in the README.
- If the window is cut off, leave fullscreen, resize the window and restart the game.
- Note your screen resolution and display scaling when you report layout problems.

## Results look wrong

- Press F9 to restart a test cleanly before comparing results.
- Check whether the timer started before you were ready.
- Note the game mode, text length and keyboard layout with any result you report.

## The project does not build

- Confirm your IDE is using JDK 17 or newer for the project.
- Read the first compiler error and check that the source folders are marked correctly.
- Do not delete test files to make a build pass. Report the failing test and its output instead.

## Still stuck

Search existing issues first. If you open a new issue, include the SpeedTyping version or commit, operating system, Java version, steps to reproduce, expected behaviour, actual behaviour and relevant error output.
