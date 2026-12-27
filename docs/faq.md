# Frequently asked questions

## What is SpeedTyping?

SpeedTyping is a Java desktop application for practising typing speed and accuracy. It shows a text to type, highlights mistakes as you go and reports your words per minute and accuracy at the end of a test.

## How do I run it?

Download the release archive from the [releases page](https://github.com/OleninsHelvijs/SpeedTyping/releases), unpack it and run the jar:

```bash
java -jar SpeedTyping.jar
```

You need a Java runtime installed. If the command is not found, install Java first and check that `java -version` works in the same terminal.

## How is the score calculated?

Words per minute is based on the characters you typed correctly during the test, scaled to one minute and divided by the standard five characters per word. Accuracy is the share of typed characters that matched the target text. Both values are shown when the test finishes.

## Can I change the test text or duration?

Use the options in the application to choose a different text or test length before you start. If the option you want is not there, open an issue describing the practice mode you would like and how it should be scored.

## The window does not open. What should I check?

Run the jar from a terminal instead of double clicking it, so that any error message stays visible. Check the Java version, confirm that you unpacked the whole release archive and copy the exact error into your report. The [README](../README.md) has the current run instructions.

## How do I report a problem or suggest a feature?

Open an issue with your operating system, Java version, the SpeedTyping release, what you expected, what happened instead and the steps that reproduce it. For a scoring problem, include the text you typed, the test duration and the result the application showed.
