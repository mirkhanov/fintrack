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

class AutoBackupTest {

    @Test
    void backupWritesCsvAndCreatesFolder(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("sub").resolve("backup.csv");
        List<Transaction> data = List.of(TransactionFactory.create(TransactionType.EXPENSE,
                new BigDecimal("100"), Category.FOOD, LocalDate.of(2026, 11, 1), "Lunch"));

        new AutoBackup(() -> data, new CsvService(), file, 5).backupNow();

        assertEquals(2, Files.readAllLines(file).size()); // header + 1 row
    }

    @Test
    void fileWithoutFolderWorks() throws Exception {
        Path file = Path.of("autobackup-test.csv"); // relative, no parent folder
        try {
            new AutoBackup(List::of, new CsvService(), file, 5).backupNow();
            assertTrue(Files.exists(file));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void failureIsLoggedNotThrown(@TempDir Path dir) {
        AutoBackup backup = new AutoBackup(() -> { throw new IllegalStateException("db down"); },
                new CsvService(), dir.resolve("backup.csv"), 5);
        assertDoesNotThrow(backup::backupNow);
    }
}
