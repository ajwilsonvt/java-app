package toolsuite.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/**
 * Asks for input and output files and refuses unsafe choices: unreadable
 * inputs, output equal to the input, missing output folders, and overwriting
 * an existing file without explicit confirmation.
 */
final class FilePrompts {

    private final Console console;
    private final Path workingDirectory;

    FilePrompts(Console console, Path workingDirectory) {
        this.console = console;
        this.workingDirectory = workingDirectory;
    }

    /** Returns a readable regular file, or null if the user cancels with a blank line. */
    Path askInput(String prompt) throws IOException {
        while (true) {
            Path path = askPath(prompt + " (blank to cancel): ");
            if (path == null) {
                return null;
            }
            if (!Files.isRegularFile(path)) {
                console.println("No such file: " + path);
            } else if (!Files.isReadable(path)) {
                console.println("File is not readable: " + path);
            } else {
                return path;
            }
        }
    }

    /** Returns a safe output path distinct from the input, or null if the user cancels. */
    Path askOutput(String prompt, Path input) throws IOException {
        while (true) {
            Path path = askPath(prompt + " (blank to cancel): ");
            if (path == null) {
                return null;
            }
            Path parent = path.getParent();
            if (isSameFile(path, input)) {
                console.println("Output must be a different file from the input; the source is never overwritten.");
            } else if (Files.isDirectory(path)) {
                console.println("That is a folder. Enter a file name.");
            } else if (parent == null || !Files.isDirectory(parent)) {
                console.println("Folder does not exist: " + parent);
            } else if (!Files.isWritable(parent)) {
                console.println("Folder is not writable: " + parent);
            } else if (Files.exists(path) && !console.confirm(path + " exists. Replace it?")) {
                console.println("Choose another name.");
            } else {
                return path;
            }
        }
    }

    private Path askPath(String prompt) throws IOException {
        while (true) {
            String reply = console.ask(prompt);
            if (reply == null || reply.isEmpty()) {
                return null;
            }
            try {
                return workingDirectory.resolve(stripQuotes(reply)).toAbsolutePath().normalize();
            } catch (InvalidPathException e) {
                console.println("Not a valid path: " + reply);
            }
        }
    }

    private static boolean isSameFile(Path a, Path b) throws IOException {
        if (a.equals(b)) {
            return true;
        }
        return Files.exists(a) && Files.exists(b) && Files.isSameFile(a, b);
    }

    /** Terminals that drag-and-drop a file often wrap the path in quotes. */
    private static String stripQuotes(String path) {
        if (path.length() >= 2) {
            char first = path.charAt(0);
            char last = path.charAt(path.length() - 1);
            if ((first == '"' || first == '\'') && first == last) {
                return path.substring(1, path.length() - 1);
            }
        }
        return path;
    }
}
