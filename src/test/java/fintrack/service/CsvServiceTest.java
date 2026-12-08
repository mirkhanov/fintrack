package fintrack.service;

import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvServiceTest {

    private final CsvService csv = new CsvService();

    @Test
    void exportThenImportRoundTrip(@TempDir Path dir) {
        Path file = dir.resolve("t.csv");
        List<Transaction> original = List.of(
                TransactionFactory.create(TransactionType.INCOME, new BigDecimal("5000000"), Category.SALARY,
                        LocalDate.of(2026, 11, 1), "Salary, November"),
                TransactionFactory.create(TransactionType.EXPENSE, new BigDecimal("35000.50"), Category.FOOD,
                        LocalDate.of(2026, 11, 2), "Lunch at \"Rayhon\""));

        csv.exportTo(original, file);
        CsvService.ImportResult result = csv.importFrom(file);

        assertEquals(List.of(), result.errors());
        assertEquals(2, result.imported().size());
        Transaction food = result.imported().get(1);
        assertEquals("35000.50", food.getAmount().toPlainString());
        assertEquals("Lunch at \"Rayhon\"", food.getDescription());
        assertEquals("Salary, November", result.imported().get(0).getDescription());
    }

    @Test
    void badRowsAreSkippedWithLineNumbers(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("bad.csv");
        Files.writeString(file, String.join("\n",
                CsvService.HEADER,
                "EXPENSE,100,FOOD,2026-11-01,ok",
                "EXPENSE,-5,FOOD,2026-11-01,negative",
                "EXPENSE,abc,FOOD,2026-11-01,not a number",
                "",
                "INCOME,10,SALARY,2026-11-02"));

        CsvService.ImportResult result = csv.importFrom(file);

        assertEquals(2, result.imported().size());
        assertEquals(2, result.errors().size());
        assertTrue(result.errors().get(0).startsWith("Line 3: "), result.errors().get(0));
        assertTrue(result.errors().get(1).startsWith("Line 4: "), result.errors().get(1));
    }
}
