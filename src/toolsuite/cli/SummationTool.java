package toolsuite.cli;

import java.io.IOException;
import toolsuite.math.Summation;

/** Menu entry for the 1 + 2 + ... + n calculator. */
public final class SummationTool implements Tool {

    @Override
    public String title() {
        return "Sum the numbers from 1 to n";
    }

    @Override
    public void run(Console console) throws IOException {
        while (true) {
            String reply = console.ask(String.format("n (0 to %,d, blank to cancel): ", Summation.MAX_N));
            if (reply == null || reply.isEmpty()) {
                return;
            }
            try {
                long n = Summation.parseN(reply);
                console.println(String.format("1 + 2 + ... + %,d = %,d", n, Summation.sumTo(n)));
                return;
            } catch (IllegalArgumentException e) {
                console.println(e.getMessage());
            }
        }
    }
}
