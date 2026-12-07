package toolsuite.gui;

import java.util.List;
import javax.swing.table.AbstractTableModel;
import toolsuite.workbench.Edit;

/** Shows one window of the edit script. The status column is text, so color is never needed. */
final class PreviewTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {"Line", "Status", "Before", "After"};

    private transient List<Edit> edits = List.of();

    void show(List<Edit> next) {
        edits = next;
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return edits.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int row, int column) {
        Edit edit = edits.get(row);
        return switch (column) {
            case 0 -> edit.lineNumber();
            case 1 -> edit.kind().name().toLowerCase(java.util.Locale.ROOT);
            case 2 -> edit.before();
            default -> edit.after() == null ? "" : edit.after();
        };
    }
}
