package toolsuite;

import java.awt.GraphicsEnvironment;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import toolsuite.cli.Console;
import toolsuite.cli.DedupeTool;
import toolsuite.cli.GlossaryTool;
import toolsuite.cli.SummationTool;
import toolsuite.cli.Tool;
import toolsuite.gui.WorkbenchFrame;

/** Entry point: the desktop workbench, or a numbered menu when there is no display. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        // macOS reads the menu-bar name once, before the first window, and otherwise shows the class name.
        System.setProperty("apple.awt.application.name", "Toolsuite");
        boolean forceTerminal = Arrays.asList(args).contains("--terminal");
        if (!forceTerminal && !GraphicsEnvironment.isHeadless()) {
            WorkbenchFrame.launch();
            return;
        }
        Charset terminal = Charset.defaultCharset();
        Console console = new Console(
                new BufferedReader(new InputStreamReader(System.in, terminal)),
                new PrintStream(System.out, true, terminal.name()));
        run(console, Paths.get("").toAbsolutePath());
    }

    /** Runs the menu until the user quits or input ends. */
    public static void run(Console console, Path workingDirectory) throws IOException {
        List<Tool> tools = Arrays.asList(
                new SummationTool(),
                new DedupeTool(workingDirectory),
                new GlossaryTool(workingDirectory));
        console.println("Toolsuite: math and text utilities");
        while (true) {
            console.println();
            for (int i = 0; i < tools.size(); i++) {
                console.println("  " + (i + 1) + ") " + tools.get(i).title());
            }
            console.println("  q) Quit");
            String choice = console.ask("Choose: ");
            if (choice == null || choice.equalsIgnoreCase("q")) {
                console.println("Goodbye.");
                return;
            }
            Tool tool = select(tools, choice);
            if (tool == null) {
                console.println("Enter a number from 1 to " + tools.size() + ", or q.");
            } else {
                console.println();
                tool.run(console);
            }
        }
    }

    private static Tool select(List<Tool> tools, String choice) {
        if (!choice.matches("[0-9]{1,3}")) {
            return null;
        }
        int index = Integer.parseInt(choice) - 1;
        return index >= 0 && index < tools.size() ? tools.get(index) : null;
    }
}
