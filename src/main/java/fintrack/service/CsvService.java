package fintrack.service;

import fintrack.exception.DataAccessException;
import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * CSV import/export (UTF-8, with header): {@code type,amount,category,date,description}.
 * The description is quoted, a {@code "} inside it is written as {@code ""}.
 */
public class CsvService {

    public static final String HEADER = "type,amount,category,date,description";

    /** Result of an import: rows that were read, and one message per rejected row. */
    public record ImportResult(List<Transaction> imported, List<String> errors) {
    }

    /** @throws DataAccessException if the file cannot be written */
    public void exportTo(List<Transaction> transactions, Path file) {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
            for (Transaction t : transactions) {
                writer.write(String.join(",", t.getType().name(), t.getAmount().toPlainString(),
                        t.getCategory().name(), t.getDate().toString(), quote(t.getDescription())));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new DataAccessException("Could not write " + file, e);
        }
    }

    /**
     * Reads transactions from a CSV file. A bad row does not stop the import:
     * it is skipped and reported as {@code "Line 7: <reason>"}. Returned transactions are not saved yet (id 0).
     *
     * @throws DataAccessException if the file cannot be read
     */
    public ImportResult importFrom(Path file) {
        List<Transaction> imported = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // header
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    imported.add(parse(line));
                } catch (RuntimeException e) { // InvalidTransactionException, NumberFormatException, ...
                    errors.add("Line " + lineNo + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new DataAccessException("Could not read " + file, e);
        }
        return new ImportResult(imported, errors);
    }

    private static Transaction parse(String line) {
        String[] p = line.split(",", 5);
        if (p.length < 4) {
            throw new IllegalArgumentException("Expected " + HEADER);
        }
        return TransactionFactory.create(TransactionType.valueOf(p[0].trim()), new BigDecimal(p[1].trim()),
                Category.valueOf(p[2].trim()), LocalDate.parse(p[3].trim()), p.length == 5 ? unquote(p[4]) : "");
    }

    private static String quote(String s) {
        return '"' + s.replace("\r", " ").replace("\n", " ").replace("\"", "\"\"") + '"';
    }

    private static String unquote(String s) {
        String v = s.strip();
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
            v = v.substring(1, v.length() - 1).replace("\"\"", "\"");
        }
        return v;
    }
}
