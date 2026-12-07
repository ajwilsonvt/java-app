package toolsuite.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;

/** Line-oriented terminal I/O. Wrapping the streams keeps every tool scriptable in tests. */
public final class Console {

    private final BufferedReader in;
    private final PrintStream out;

    public Console(BufferedReader in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    public void println(String text) {
        out.println(text);
    }

    public void println() {
        out.println();
    }

    /** Prints the prompt and returns the trimmed reply, or null at end of input. */
    public String ask(String prompt) throws IOException {
        out.print(prompt);
        out.flush();
        String line = in.readLine();
        return line == null ? null : line.trim();
    }

    /** Asks a yes/no question until answered; end of input counts as no. */
    public boolean confirm(String question) throws IOException {
        while (true) {
            String reply = ask(question + " [y/n]: ");
            if (reply == null) {
                return false;
            }
            if (reply.equalsIgnoreCase("y") || reply.equalsIgnoreCase("yes")) {
                return true;
            }
            if (reply.equalsIgnoreCase("n") || reply.equalsIgnoreCase("no")) {
                return false;
            }
            println("Please answer y or n.");
        }
    }
}
