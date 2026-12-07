package toolsuite.gui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import toolsuite.workbench.History;
import toolsuite.workbench.StageSpec;

/** Edits the list of stages. Every change goes through the undo history. */
final class StageBar extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient History<List<StageSpec>> history = new History<>(List.of());
    private final DefaultListModel<StageSpec> model = new DefaultListModel<>();
    private final JButton undo = button("Undo", 'U');
    private final JButton redo = button("Redo", 'R');
    private final transient Runnable onChange;

    StageBar(Runnable onChange, java.util.function.Consumer<String> onError) {
        super(new BorderLayout(0, 8));
        this.onChange = onChange;
        JComboBox<StageSpec.Kind> kinds = new JComboBox<>(StageSpec.Kind.values());
        kinds.getAccessibleContext().setAccessibleName("Stage type");
        JTextField argument = new JTextField(12);
        argument.getAccessibleContext().setAccessibleName("Text to match");
        argument.setEnabled(false);
        kinds.addActionListener(e -> argument.setEnabled(((StageSpec.Kind) kinds.getSelectedItem()).needsArgument()));
        JList<StageSpec> list = new JList<>(model);
        list.getAccessibleContext().setAccessibleName("Pipeline stages, applied top to bottom");

        JButton add = button("Add stage", 'A');
        add.addActionListener(e -> {
            try {
                List<StageSpec> next = new ArrayList<>(history.present());
                next.add(new StageSpec((StageSpec.Kind) kinds.getSelectedItem(), argument.getText()));
                apply(List.copyOf(next));
            } catch (IllegalArgumentException problem) {
                onError.accept(problem.getMessage());
            }
        });
        JButton remove = button("Remove selected", 'M');
        remove.addActionListener(e -> {
            int index = list.getSelectedIndex();
            if (index >= 0) {
                List<StageSpec> next = new ArrayList<>(history.present());
                next.remove(index);
                apply(List.copyOf(next));
            }
        });
        undo.addActionListener(e -> {
            history.undo();
            refresh();
        });
        redo.addActionListener(e -> {
            history.redo();
            refresh();
        });

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(kinds);
        top.add(argument);
        top.add(add);
        JPanel bottom = new JPanel();
        bottom.add(remove);
        bottom.add(undo);
        bottom.add(redo);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(list), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        enableHistoryButtons();
    }

    List<StageSpec> stages() {
        return history.present();
    }

    private void apply(List<StageSpec> next) {
        history.push(next);
        refresh();
    }

    private void refresh() {
        model.clear();
        history.present().forEach(model::addElement);
        enableHistoryButtons();
        onChange.run();
    }

    private void enableHistoryButtons() {
        undo.setEnabled(history.canUndo());
        redo.setEnabled(history.canRedo());
    }

    private static JButton button(String label, char mnemonic) {
        JButton button = new JButton(label);
        button.setMnemonic(mnemonic);
        return button;
    }
}
