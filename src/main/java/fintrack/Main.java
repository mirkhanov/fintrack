package fintrack;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import fintrack.dao.BudgetDao;
import fintrack.dao.DatabaseManager;
import fintrack.dao.TransactionDao;
import fintrack.model.Category;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;
import fintrack.service.TransactionService;
import fintrack.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Entry point: sets up the theme, wires storage → service → GUI. */
public class Main {

    public static void main(String[] args) {
        // Theme: colors, corner radius etc. are tuned in src/main/resources/themes/FlatLaf.properties
        FlatLaf.registerCustomDefaultsSource("themes");
        FlatLightLaf.setup();

        // Any unexpected error → friendly dialog instead of a silent crash
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(null, "Something went wrong: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE)));

        // Storage: SQLite file fintrack.db in the working directory
        DatabaseManager db = DatabaseManager.getInstance();
        Runtime.getRuntime().addShutdownHook(new Thread(db::close));
        TransactionService service = new TransactionService(new TransactionDao(db));
        BudgetDao budgetDao = new BudgetDao(db);
        if (service.findAll().isEmpty()) {
            addDemoData(service);
        }

        SwingUtilities.invokeLater(() -> new MainFrame(service, budgetDao).setVisible(true));
    }

    private static void addDemoData(TransactionService service) {
        LocalDate today = LocalDate.now();
        service.add(TransactionFactory.create(TransactionType.INCOME, new BigDecimal("5000000"), Category.SALARY, today.minusDays(5), "Monthly salary"));
        service.add(TransactionFactory.create(TransactionType.EXPENSE, new BigDecimal("35000"), Category.FOOD, today.minusDays(2), "Lunch"));
        service.add(TransactionFactory.create(TransactionType.EXPENSE, new BigDecimal("120000"), Category.TRANSPORT, today.minusDays(1), "Taxi and bus"));
        service.add(TransactionFactory.create(TransactionType.EXPENSE, new BigDecimal("2500000"), Category.RENT, today, "Rent"));
    }
}
