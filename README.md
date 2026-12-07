# Toolsuite

**Java 8 · JDK only · zero dependencies**

A terminal utility suite for exact arithmetic and streaming text cleanup:

- **Summation**: exact `1 + 2 + … + n` for every `n` whose result fits in a 64-bit `long`
- **Duplicate-line remover**: keeps first-seen order and original line endings, streams files of any size
- **Glossary extractor**: turns a saved flashcard page into a tab-separated term/definition list

## Requirements

- Building needs a JDK 8 or newer. The build targets Java 8 bytecode.
- Running the JAR needs a Java 8+ runtime. No JRE is bundled.

## Usage

```sh
make build                    # compile and package build/toolsuite.jar
java -jar build/toolsuite.jar # or: make start
make test                     # dependency-free test suite, run with a 64 MB heap
```

## Layout

```
src/toolsuite/        Main menu entry point
  math/               exact summation
  text/               streaming line reader, pipeline stages, glossary extractor
  io/                 atomic file writer
  cli/                terminal prompts and the menu tools
test/toolsuite/       tests and a minimal reflection-based test runner
```

[How it works](docs/DEEP_DIVE.md)
