package travelagency.dao.jdbc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseInitializerTest {

    @Test
    @DisplayName("Скрипт делится на команды, комментарии отбрасываются")
    void splitsStatements() {
        String script = "-- комментарий\nCREATE TABLE a (id INT);\n\nINSERT INTO a VALUES (1);\n";
        assertEquals(List.of("CREATE TABLE a (id INT)", "INSERT INTO a VALUES (1)"),
                DatabaseInitializer.splitStatements(script));
    }

    @Test
    @DisplayName("Точка с запятой внутри строкового литерала не делит команду")
    void semicolonInsideQuotes() {
        List<String> result = DatabaseInitializer.splitStatements("INSERT INTO a VALUES ('x;y'); SELECT 1;");
        assertEquals(2, result.size());
        assertEquals("INSERT INTO a VALUES ('x;y')", result.get(0));
    }
}
