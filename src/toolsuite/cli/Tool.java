package toolsuite.cli;

import java.io.IOException;

/** One entry in the main menu. */
public interface Tool {

    String title();

    void run(Console console) throws IOException;
}
