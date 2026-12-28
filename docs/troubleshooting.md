# Troubleshooting

Use this guide when SpeedTyping does not start, keys are not registered as expected, or results look wrong.

## The game does not start

- Confirm JDK 26 (Java 26 or newer) is installed if you run the game from source.
- SpeedTyping is run from source only. There is no Windows release, launcher or installer to download.
- Copy the exact error message and note your operating system and Java version.

## Keys do not register or the wrong characters appear

- Click inside the game window so it has keyboard focus.
- Turn off caps lock and check whether your system layout changed. There is no in-game keyboard layout selection to change.

## Fullscreen or window size problems

- Press Enter to toggle fullscreen, as described in the README.
- If the window is cut off, leave fullscreen, resize the window and restart the game.
- Note your screen resolution and display scaling when you report layout problems.

## Results look wrong

- Press Esc to restart a test cleanly before comparing results.
- Check whether the timer started before you were ready.
- Note the game mode, text length and keyboard layout with any result you report.

## The project does not build

- Confirm your IDE is using JDK 26 (Java 26 or newer) for the project.
- Read the first compiler error and check that the source folders are marked correctly.
- Do not delete test files to make a build pass. Report the failing test and its output instead.

## Still stuck

Search existing issues first. If you open a new issue, include the SpeedTyping version or commit, operating system, Java version, steps to reproduce and the exact error or result you saw.
