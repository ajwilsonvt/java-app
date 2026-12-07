package toolsuite.gui;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** The desktop window: a text tab and a math tab. */
public final class WorkbenchFrame {

    private WorkbenchFrame() {
    }

    public static void launch() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
                // The cross-platform look and feel is a working fallback.
            }
            JFrame frame = new JFrame("Toolsuite");
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Text", new TextPanel());
            tabs.addTab("Sum", new MathPanel());
            tabs.getAccessibleContext().setAccessibleName("Tools");
            frame.setContentPane(tabs);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(960, 640);
            frame.setLocationByPlatform(true);
            frame.setVisible(true);
        });
    }
}
