package travelagency.ui.support;

import javax.swing.JTable;
import javax.swing.table.TableColumnModel;

/** Настройка внешнего вида таблиц. */
public final class Tables {

    private Tables() {
    }

    /** Задаёт предпочтительную ширину столбцов (в пикселях) по порядку. */
    public static void setWidths(JTable table, int... widths) {
        TableColumnModel columns = table.getColumnModel();
        for (int i = 0; i < widths.length && i < columns.getColumnCount(); i++) {
            columns.getColumn(i).setPreferredWidth(widths[i]);
        }
    }
}
