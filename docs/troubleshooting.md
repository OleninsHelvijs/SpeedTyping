# Troubleshooting

Use this guide when SpeedTyping does not start, keys are not registered as expected, or results look wrong.

## The game does not start

- Confirm JDK 9 or newer is installed if you run the game from source. CI builds with JDK 17.
- On Windows, unzip the downloaded release fully before opening the launcher. The launcher needs the Java runtime that is bundled next to it in the zip, so it will not start from inside the archive.
- If Windows SmartScreen warns about the download, check that you downloaded it from the project release page before choosing More info and Run anyway.
- Copy the exact error message and note your operating system and Java version.

## Keys do not register or the wrong characters appear

- Click inside the game window so it has keyboard focus.
- Turn off caps lock and check whether your system layout changed.
- If punctuation is wrong, select the keyboard layout that matches your physical keyboard in Options > Keyboard layout.

## Fullscreen or window size problems

- Press F11 or Alt+Enter to toggle fullscreen, as described in the README.
- If the window is cut off, leave fullscreen, resize the window and restart the game.
- Note your screen resolution and display scaling when you report layout problems.

## Results look wrong

- During a level, pressing Esc or switching windows pauses the game and hides the characters. Press Esc to resume, or choose Restart or Level select.
- When a level ends, press R on the results screen to retry it, Enter for the next level or Esc for level select.
- The timer starts on your first keypress, so take your time before you start typing.
- Note the level and keyboard layout with any result you report.

## The project does not build

- Confirm you are using JDK 9 or newer (in your IDE too, if you use one). CI builds with JDK 17.
- There is no Maven, Gradle or IDE project: the game builds with `javac --release 8 -d out src/*.java`. Read the first compiler error.
- See [CONTRIBUTING.md](../CONTRIBUTING.md) for the build and test commands.
- Do not delete test files to make a build pass. Report the failing test and its output instead.

## Still stuck

Search existing issues first. If you open a new issue, include the SpeedTyping version or commit, operating system, Java version, steps to reproduce and the exact error or result you saw.
