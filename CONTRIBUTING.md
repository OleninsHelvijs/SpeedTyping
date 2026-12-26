# Contributing to SpeedTyping

Thanks for helping with SpeedTyping. New contributors and students are welcome.

## Before you start

- Check the open issues and pull requests so that you do not duplicate work.
- For a larger change, open an issue first and describe what you plan to do.
- Keep each pull request focused on one change.

## Build and run

You need JDK 17 or newer.

```bash
javac -d out src/*.java
java -cp out Main
```

## Run the tests

Compile the game and the tests, then run the smoke test with assertions enabled. On a headless Linux machine, use `xvfb-run` because the test creates Swing windows.

```bash
javac -d out src/*.java
javac -cp out -d test-out test/*.java
xvfb-run java -ea -cp out:test-out SmokeTest
```

On a machine with a display, you can leave out `xvfb-run`.

## Pull requests

- Explain what changed and why.
- Say how you tested the change.
- Update the README when behaviour or setup steps change.
- Do not include compiled `.class` files or local IDE settings.
