# Contributing to SpeedTyping

Thanks for helping with SpeedTyping. This is a small Java Swing typing game,
and it welcomes new contributors and students. Small, focused changes are
the easiest to review and merge.

## Before you start

- Look through the open issues. If one matches what you want to do, leave a
  comment saying you would like to take it, so two people do not work on the
  same thing.
- If you have a new idea, open an issue first using the feature idea
  template, especially for anything that changes how the game plays.
- Found a bug? Open an issue using the bug report template and include your
  operating system, Java version, and steps to reproduce it.

## Set up your copy

You need a JDK. The build workflow uses Temurin 17 and compiles with
`--release 8`, so any JDK from 17 upwards should work, and the game itself
runs on Java 8 or newer. There is no Maven or Gradle build: the sources in
`src/` are compiled directly with `javac`.

1. Fork this repository and clone your fork.
2. Create a branch for your change, for example `fix-wpm-calculation`.
3. Compile and run the game:

   ```bash
   javac --release 8 -d out src/*.java
   java -cp out SpeedTyping
   ```

   On Windows, the same two commands work in PowerShell or Command Prompt.

## Run the tests

The tests in `test/` are plain Java programs with assertions, so run them
with `-ea`:

```bash
javac --release 8 -cp out -d test-out test/*.java
java -ea -cp out:test-out GameStateTest
```

On Windows, use a semicolon in the class path:

```powershell
java -ea -cp "out;test-out" GameStateTest
```

There is also `SmokeTest`, which plays through the screens and needs a
display. CI runs it on a virtual screen. If you change a screen, run it
locally if you can, and say in your pull request whether you did.

Please make sure the game still compiles and `GameStateTest` passes before
opening a pull request. The Build workflow runs the same checks on every
pull request and posts the end of the log as a comment if something fails.

## Where things live

| Path | What is in it |
| --- | --- |
| `src/SpeedTyping.java` | Entry point and the Swing screens |
| `src/GameState.java` | Game rules and scoring, kept free of Swing so it can be tested |
| `test/` | `GameStateTest` and the `SmokeTest` play-through |
| `.github/workflows/build.yml` | CI: compile, tests, screenshots, jar and Windows app |

If you add a game rule, put it in `GameState` and add a check to
`GameStateTest`. Keep Swing code in `SpeedTyping`.

## Style

- Match the style of the file you are editing: four-space indentation,
  braces on the same line, and short comments that explain why rather than
  what.
- Keep each pull request to one change. Unrelated tidy-ups make review
  harder.
- Do not commit compiled classes, jars, screenshots or IDE files. The
  `.gitignore` already covers the usual ones.

## Open a pull request

1. Push your branch to your fork.
2. Open a pull request against `master` and fill in the template: what
   changed, how you tested it, and a screenshot if you changed a screen.
3. Link the issue it fixes, for example `Closes #12`.
4. Check that the Build workflow passes, and reply to any review comments.

That is it. If anything here is unclear, open an issue and ask.
