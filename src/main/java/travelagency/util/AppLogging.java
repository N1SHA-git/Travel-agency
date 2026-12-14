package travelagency.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Настройка java.util.logging: вывод в файл с ротацией (до 5 файлов по 1 МБ) и в консоль.
 * Уровни: INFO, WARNING, SEVERE.
 */
public final class AppLogging {

    private static final String ROOT_LOGGER_NAME = "travelagency";
    private static final int MAX_FILE_BYTES = 1_000_000;
    private static final int FILE_COUNT = 5;

    private AppLogging() {
    }

    public static void configure(Path logDirectory) {
        Logger root = Logger.getLogger(ROOT_LOGGER_NAME);
        root.setUseParentHandlers(false);
        root.setLevel(Level.INFO);

        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(Level.INFO);
        console.setFormatter(new LineFormatter());
        root.addHandler(console);

        try {
            Files.createDirectories(logDirectory);
            FileHandler file = new FileHandler(logDirectory.resolve("travel-agency-%g.log").toString(),
                    MAX_FILE_BYTES, FILE_COUNT, true);
            file.setEncoding("UTF-8");
            file.setLevel(Level.INFO);
            file.setFormatter(new LineFormatter());
            root.addHandler(file);
        } catch (IOException e) {
            root.log(Level.WARNING, "Не удалось открыть файл журнала в каталоге " + logDirectory, e);
        }
    }

    /** Формат строки: [дата время] УРОВЕНЬ класс - сообщение. */
    private static final class LineFormatter extends Formatter {

        private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        @Override
        public String format(LogRecord record) {
            StringBuilder sb = new StringBuilder();
            sb.append('[').append(LocalDateTime.now().format(TIME)).append("] ")
                    .append(String.format("%-7s", record.getLevel().getName())).append(' ')
                    .append(record.getLoggerName()).append(" - ")
                    .append(formatMessage(record)).append(System.lineSeparator());
            if (record.getThrown() != null) {
                StringWriter trace = new StringWriter();
                record.getThrown().printStackTrace(new PrintWriter(trace));
                sb.append(trace);
            }
            return sb.toString();
        }
    }
}
