package travelagency.ui.support;

import javax.swing.table.AbstractTableModel;
import java.util.List;
import java.util.function.Function;

/** Универсальная модель таблицы: столбцы описываются заголовком и функцией извлечения значения. */
public final class RecordTableModel<T> extends AbstractTableModel {

    /** Описание одного столбца. */
    public record Column<T>(String title, Function<T, Object> getter) {
    }

    private final List<Column<T>> columns;
    private List<T> rows = List.of();

    public RecordTableModel(List<Column<T>> columns) {
        this.columns = columns;
    }

    public void setRows(List<T> newRows) {
        this.rows = List.copyOf(newRows);
        fireTableDataChanged();
    }

    public T rowAt(int index) {
        return rows.get(index);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).title();
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        return columns.get(columnIndex).getter().apply(rows.get(rowIndex));
    }
}
