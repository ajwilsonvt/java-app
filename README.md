# Toolsuite

**Java 21 · Swing · JDK only · zero dependencies**

A desktop and terminal utility suite for exact arithmetic and streaming text cleanup:

- **Text workbench**: compose stages, page through every change before exporting, undo and redo
- **Summation**: exact `1 + 2 + … + n` for every `n` whose result fits in a 64-bit `long`
- **Duplicate-line remover**: keeps first-seen order and original line endings, streams files of any size
- **Glossary extractor**: turns a saved flashcard page into a tab-separated term/definition list

## Requirements

- Building needs a JDK 21 or newer (`sdk env` picks the pinned one).
- Running the JAR needs a Java 21+ runtime. No JRE is bundled.

## Usage

```sh
make build                    # compile and package build/toolsuite.jar
java -jar build/toolsuite.jar # desktop workbench (or: make start)
java -jar build/toolsuite.jar --terminal # menu; automatic without a display
make test                     # dependency-free test suite, run with a 64 MB heap
```

## Layout

```
src/toolsuite/        Main menu entry point
  math/               exact summation
  text/               streaming line reader, pipeline stages, glossary extractor
  io/                 atomic file writer
  cli/                terminal prompts and the menu tools
  workbench/          stage descriptions, history, paged preview, export
  gui/                Swing views over the workbench models
test/toolsuite/       tests and a minimal reflection-based test runner
```

[How it works](docs/DEEP_DIVE.md)
