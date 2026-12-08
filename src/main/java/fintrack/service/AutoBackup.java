package fintrack.service;

import fintrack.model.Transaction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Periodically exports all transactions to a CSV file on a background thread. Errors are logged, never thrown. */
public class AutoBackup {

    private static final Logger LOG = Logger.getLogger(AutoBackup.class.getName());

    /** {@code ~/.fintrack/backup.csv} */
    public static final Path DEFAULT_FILE = Path.of(System.getProperty("user.home"), ".fintrack", "backup.csv");

    private final Supplier<List<Transaction>> source;
    private final CsvService csv;
    private final Path file;
    private final long periodMinutes;
    private ScheduledExecutorService scheduler;

    /** Backs up to {@link #DEFAULT_FILE} every 5 minutes. */
    public AutoBackup(Supplier<List<Transaction>> source, CsvService csv) {
        this(source, csv, DEFAULT_FILE, 5);
    }

    public AutoBackup(Supplier<List<Transaction>> source, CsvService csv, Path file, long periodMinutes) {
        this.source = source;
        this.csv = csv;
        this.file = file;
        this.periodMinutes = periodMinutes;
    }

    /** Starts the schedule (first backup after one period). Calling it twice has no effect. */
    public synchronized void start() {
        if (scheduler != null) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "auto-backup");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::backupNow, periodMinutes, periodMinutes, TimeUnit.MINUTES);
    }

    /** Stops the schedule and writes one last backup. */
    public synchronized void stop() {
        if (scheduler == null) {
            return;
        }
        scheduler.shutdownNow();
        scheduler = null;
        backupNow();
    }

    /** Writes the backup right away. Any failure is logged so the app keeps running. */
    public void backupNow() {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            csv.exportTo(source.get(), file);
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Auto-backup to " + file + " failed", e);
        }
    }
}
