package toolsuite.gui;

import java.awt.BorderLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import toolsuite.text.PipelineReport;
import toolsuite.workbench.Exporter;
import toolsuite.workbench.PreviewPage;
import toolsuite.workbench.Previewer;
import toolsuite.workbench.StageSpec;

/** Open, compose, preview and export. File work runs off the event thread. */
final class TextPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int PAGE_SIZE = 200;

    private final PreviewTableModel table = new PreviewTableModel();
    private final JLabel status = new JLabel("Open a UTF-8 text file to begin.");
    private final JButton previous = new JButton("Previous page");
    private final JButton next = new JButton("Next page");
    private final JButton export = new JButton("Export…");
    private final StageBar stages = new StageBar(() -> show(1), status::setText);
    private transient Path source;
    private long firstLine = 1;
    private int request;

    TextPanel() {
        super(new BorderLayout(12, 8));
        JButton open = new JButton("Open…");
        open.setMnemonic('O');
        export.setMnemonic('E');
        previous.setMnemonic('P');
        next.setMnemonic('N');
        open.addActionListener(e -> open());
        export.addActionListener(e -> export());
        previous.addActionListener(e -> show(Math.max(1, firstLine - PAGE_SIZE)));
        next.addActionListener(e -> show(firstLine + PAGE_SIZE));
        previous.setEnabled(false);
        next.setEnabled(false);
        export.setEnabled(false);

        JPanel bar = new JPanel();
        bar.add(open);
        bar.add(previous);
        bar.add(next);
        bar.add(export);
        JTable view = new JTable(table);
        view.getAccessibleContext().setAccessibleName("Preview of changes");
        add(bar, BorderLayout.NORTH);
        add(stages, BorderLayout.WEST);
        add(new JScrollPane(view), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
    }

    private void open() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            source = chooser.getSelectedFile().toPath();
            export.setEnabled(true);
            show(1);
        }
    }

    private void show(long from) {
        if (source == null) {
            return;
        }
        int ticket = ++request;
        Path file = source;
        var specs = stages.stages();
        status.setText("Reading…");
        new SwingWorker<PreviewPage, Void>() {
            @Override
            protected PreviewPage doInBackground() throws IOException {
                return Previewer.page(file, StageSpec.pipeline(specs), from, PAGE_SIZE);
            }

            @Override
            protected void done() {
                if (ticket != request) {
                    return;
                }
                try {
                    PreviewPage page = get();
                    firstLine = page.firstLine();
                    table.show(page.edits());
                    previous.setEnabled(firstLine > 1);
                    next.setEnabled(page.hasMore());
                    status.setText(page.edits().isEmpty() ? file.getFileName() + " has no lines here."
                            : String.format("%s: lines %,d to %,d", file.getFileName(), firstLine,
                                    firstLine + page.edits().size() - 1));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    table.show(java.util.List.of());
                    status.setText("Cannot preview: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void export() {
        JFileChooser chooser = new JFileChooser(source.toFile().getParentFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = source;
        Path target = chooser.getSelectedFile().toPath();
        Exporter.Risk risk;
        try {
            risk = Exporter.risk(file, target);
        } catch (IOException e) {
            status.setText("Cannot export: " + e.getMessage());
            return;
        }
        if (risk != Exporter.Risk.NONE && !confirm(risk, target)) {
            status.setText("Export cancelled. Nothing was written.");
            return;
        }
        var pipeline = StageSpec.pipeline(stages.stages());
        export.setEnabled(false);
        status.setText("Exporting…");
        new SwingWorker<PipelineReport, Void>() {
            @Override
            protected PipelineReport doInBackground() throws IOException {
                return Exporter.export(file, pipeline, target, risk);
            }

            @Override
            protected void done() {
                export.setEnabled(true);
                try {
                    status.setText("Saved " + target.getFileName() + " (" + get() + ").");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    status.setText("Export failed: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private boolean confirm(Exporter.Risk risk, Path target) {
        String question = risk == Exporter.Risk.REPLACES_SOURCE
                ? "This replaces the file you opened. The original text will be lost. Continue?"
                : target.getFileName() + " already exists. Replace it?";
        return JOptionPane.showConfirmDialog(this, question, "Confirm replace",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
