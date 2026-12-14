package travelagency.dto;

import java.util.List;

/** Универсальная таблица отчёта: заголовки столбцов и строки в текстовом виде. */
public record ReportTable(String title, List<String> columns, List<List<String>> rows) {

    public ReportTable {
        columns = List.copyOf(columns);
        rows = List.copyOf(rows);
    }
}
