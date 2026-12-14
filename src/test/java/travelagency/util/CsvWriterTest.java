package travelagency.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvWriterTest {

    @Test
    @DisplayName("Значения с разделителем и кавычками экранируются")
    void escapesSpecialCharacters() {
        assertEquals("a;b", CsvWriter.line(List.of("a", "b")));
        assertEquals("\"a;b\";\"say \"\"hi\"\"\"", CsvWriter.line(List.of("a;b", "say \"hi\"")));
    }

    @Test
    @DisplayName("Файл записывается в UTF-8 с BOM")
    void writesUtf8WithBom() throws IOException {
        Path file = Files.createTempFile("export", ".csv");
        try {
            CsvWriter.write(file, List.of(List.of("Страна", "Цена"), List.of("Турция", "1450,00")));
            byte[] bytes = Files.readAllBytes(file);
            assertTrue(bytes[0] == (byte) 0xEF && bytes[1] == (byte) 0xBB && bytes[2] == (byte) 0xBF);
            String text = new String(bytes, StandardCharsets.UTF_8);
            assertTrue(text.contains("Страна;Цена"));
            assertTrue(text.contains("Турция;1450,00"));
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
