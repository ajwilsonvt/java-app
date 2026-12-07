# How Toolsuite works

Toolsuite is a small Java 21 desktop and terminal program with three utilities: exact summation, duplicate-line removal, and glossary extraction from saved web pages. Each one is simple on its own. The interesting part is doing them **correctly** — no overflow, no lost line endings, no corrupted output, no running out of memory — with nothing but the JDK. This document walks through each technique and the trap it avoids.

## 1. Exact summation without overflow

The sum `1 + 2 + … + n` has the closed form `n(n+1)/2`. Computed as written, the product `n(n+1)` overflows a 64-bit `long` long before the final result does, because the division comes too late.

Exactly one of `n` and `n+1` is even. Halving that factor first keeps every intermediate value no larger than the result:

```java
long a = n, b = n + 1;
if (a % 2 == 0) a /= 2; else b /= 2;
return Math.multiplyExact(a, b);
```

`Math.multiplyExact` throws instead of silently wrapping, so overflow can never become a wrong answer. The largest valid input then follows from the algebra. At `n = 2³² − 1`, the sum is `2⁶³ − 2³¹`, which still fits. At `n = 2³²`, it is `2⁶³ + 2³¹`, which does not. The supported domain is therefore exactly `0 … 4,294,967,295`, and the tests pin both edges.

Input parsing compares the input with `BigInteger` before narrowing it to a `long`. A 30-digit number is reported as "would overflow" instead of throwing `NumberFormatException`.

## 2. Lines that remember how they ended

`BufferedReader.readLine()` discards the line terminator. A file that mixes `\r\n` and `\n` endings, or has no final newline, comes back altered after a read/write round trip.

`LineReader` returns `Line` values that carry their content and their terminator separately: `"\n"`, `"\r\n"`, `"\r"`, or `""` for a last line with no newline. Transformations compare and edit `content()`. Writers emit `text()`, which is content plus the original terminator. As a result:

- untouched lines are written back byte-for-byte
- a file without a trailing newline stays without one
- `\r\n` and `\n` lines with the same content still count as duplicates, because comparison ignores the terminator

The reader holds one line at a time, so its memory use is bounded by the longest line, not by the file.

## 3. Strict UTF-8, with the right line number

Java's default decoding quietly replaces invalid bytes with `U+FFFD`. A cleanup tool that does this corrupts the file it was asked to clean. Toolsuite decodes with `CodingErrorAction.REPORT`, so invalid input stops the run before anything is written.

A subtle trap: `InputStreamReader` decodes ahead in large blocks. If a block contains a bad byte, it throws immediately, before the caller has seen the valid text that came before the bad byte. The error would then always appear to be on line 1. `StrictUtf8Reader` drives a `CharsetDecoder` directly. When decoding fails, it hands out every character decoded so far and only then raises the error. `LineReader` can therefore say "not valid UTF-8 (line 2)" and be right.

## 4. Deduplication in bounded memory

Removing duplicates requires remembering what has already been seen. Storing every distinct line would make memory grow with the file's size. `DistinctSet` stores a **32-byte SHA-256 digest** per distinct line instead, so memory is proportional to the number of distinct lines, regardless of how long they are or how large the file is.

- **Collisions.** Two different lines sharing a SHA-256 digest is far less likely than a hardware memory error, so the digest is treated as identity.
- **Cap.** A configurable cap turns pathological input (hundreds of millions of distinct lines) into a clear message instead of an `OutOfMemoryError`.
- **Proof.** `LargeStreamTest` streams about 220 MB of generated text through the pipeline with a 64 MB heap.

## 5. A pipeline that never reorders

Text operations are `LineStage`s. Each stage receives a line and returns it unchanged, returns it rewritten, or returns `null` to remove it. Because no stage can reorder or insert lines, a run produces a simple per-line story: kept, changed, or removed. `Pipeline` reports exact counts and notifies a listener with the original line numbers.

Stages can hold state; dedupe remembers what it has seen. The pipeline is therefore built from **stage factories** (`Supplier<LineStage>`), not stage instances, and every run starts fresh. That makes the user-facing flow safe and simple:

1. **Preview pass**: stream the file, count, and show the first few removals.
2. The user chooses an output file.
3. **Write pass**: stream the same file through an identical, freshly built pipeline.

Two passes over a file are cheaper than buffering it, and the preview always matches what gets written.

## 6. Writes that cannot half-happen

The original prototype appended to `output.txt` with `FileWriter(file, true)`, so a second run silently doubled the output. `AtomicFileWriter` fixes the whole class of problems:

- Output goes to a temporary file **in the destination folder**, so the final move stays on the same filesystem.
- `commit()` moves the temporary file over the target with `ATOMIC_MOVE`. Readers see either the old file or the complete new one, never a partial file.
- If anything fails first (malformed input, a full disk, an exception), `close()` deletes the temporary file and the target is untouched.

The prompts add the human safeguards. Output must be a different file from the input (checked with `Files.isSameFile`, so symlinks and `./` tricks don't slip through), and replacing an existing file needs an explicit "y".

## 7. Glossary extraction as a streaming scanner

Saved flashcard pages mark each term and definition with a class such as `lang-en`:

```html
<span class="card-text lang-en">ephemeral</span>
<span class="card-text lang-en">lasting a very short time</span>
```

The first version split the whole page with a regular expression on `<`, `>` and `lang-`. That is fragile: it breaks when an attribute is added or when the quote style changes. `GlossaryExtractor` is instead a small character-level state machine:

- **Outside a tag**, text is captured only if the last opening tag carried the requested `lang-<code>` class token.
- **Inside a tag**, characters are collected (up to a cap) and the `class` attribute is parsed when the tag closes.
- Captured text has entities decoded (`&amp;`, `&#x26;`, `&nbsp;`) and whitespace collapsed. Matches alternate term, definition.

Duplicate terms keep their first definition, using the same digest set as dedupe. Output rows are TSV with `\t`, `\n`, `\r` and `\` escaped, so a definition containing a tab cannot shift columns. The scanner holds at most one tag and one text run, so page size doesn't matter.

## 8. Testing with only the JDK

Pulling JUnit in would add a download and a build tool to a project that otherwise needs neither. The suite instead carries about 100 lines of test infrastructure: a `@Test` annotation, a few assertions, and a `TestRunner`. The runner walks the compiled test folder, loads every `*Test` class, invokes its `@Test` methods, and exits non-zero on failure.

The tests follow the same layering as the code:

- **Unit tests** cover the pure pieces: summation boundaries, terminator handling, dedupe policies, and entity decoding.
- **Contract-style tests** cover the atomic writer: success replaces the target, and failure leaves it byte-for-byte intact with no stray temp files.
- **Journey tests** drive the real menu with scripted keystrokes against a temp folder. Since a CLI has no browser to automate, this is its end-to-end test. They check that the source file is never overwritten, that an existing output needs confirmation, and that malformed input writes nothing.

## 9. Previewing changes without a diff algorithm

A general diff has to compare two sequences because anything may have moved. Pipeline stages cannot reorder or insert lines, so each input line is simply kept, changed or removed where it stands. The edit script falls out of the same streaming pass that does the work.

`Previewer` collects only the requested window and stops reading once it is full. Dedupe depends on every earlier line, so a later page replays from the top of the file. That trades time for memory: paging deep into a huge file re-reads it, but never holds it. Long lines are clipped for display only, and the dedupe stage is capped at two million distinct lines to protect the heap.

## 10. Undo as configurations, not copies

The workbench stores a history of immutable `List<StageSpec>` values. Undo restores an earlier list and the preview is recomputed, so undo costs a few bytes per step however large the file is.

## 11. Replacing files deliberately

Export asks what it is about to destroy: nothing, another file, or the opened source. The caller must pass back that exact answer as confirmation, so a "replace this other file" yes can never authorize overwriting the source. The source stream is closed before the atomic move.

## 12. A thin Swing layer

Swing code only wires controls to the models above, and file work runs on a `SwingWorker`. A request counter discards a slow preview that finishes after a newer one. Controls have mnemonics and accessible names, and change status is written as text rather than shown by color. The window itself has no automated test; the models underneath do.

The build targets `--release 21`, a long-term release that provides records and exhaustive switch expressions. A runtime image made with `jpackage` would remove the Java install for end users, but none is supplied here.
