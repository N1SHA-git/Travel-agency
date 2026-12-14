package travelagency.util;

import travelagency.exception.ExportException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Запись CSV стандартными средствами JDK (java.nio.file).
 * Кодировка UTF-8 с BOM и разделитель «;» - так файл корректно открывается в Excel.
 */
public final class CsvWriter {

    private static final char SEPARATOR = ';';
    private static final String BOM = "\uFEFF";

    private CsvWriter() {
    }

    public static void write(Path target, List<List<String>> rows) {
        String content = BOM + rows.stream()
                .map(CsvWriter::line)
                .collect(Collectors.joining("\r\n")) + "\r\n";
        try {
            Path parent = target.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(target, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ExportException("Не удалось записать файл " + target + ": " + e.getMessage(), e);
        }
    }

    static String line(List<String> cells) {
        return cells.stream().map(CsvWriter::escape).collect(Collectors.joining(String.valueOf(SEPARATOR)));
    }

    static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(SEPARATOR) >= 0 || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
