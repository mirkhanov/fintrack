package fintrack.dao;

import fintrack.exception.DataAccessException;
import fintrack.model.Budget;
import fintrack.model.Category;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** SQLite storage for budgets. A budget is identified by (category, month), so this is not a {@link Repository}. */
public class BudgetDao {

    private final DatabaseManager db;

    public BudgetDao(DatabaseManager db) {
        this.db = db;
    }

    /** Inserts the budget, or overwrites the limit if one already exists for that category and month. */
    public void save(Budget b) {
        String sql = """
                INSERT INTO budgets (category, month, limit_amount) VALUES (?, ?, ?)
                ON CONFLICT(category, month) DO UPDATE SET limit_amount = excluded.limit_amount""";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, b.getCategory().name());
            ps.setString(2, b.getMonth().toString());
            ps.setString(3, b.getLimit().toPlainString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save budget", e);
        }
    }

    public Optional<Budget> find(Category category, YearMonth month) {
        String sql = "SELECT category, month, limit_amount FROM budgets WHERE category = ? AND month = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, category.name());
            ps.setString(2, month.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load budget", e);
        }
    }

    public List<Budget> findByMonth(YearMonth month) {
        return query("SELECT category, month, limit_amount FROM budgets WHERE month = ? ORDER BY category", month.toString());
    }

    /** @return all budgets, newest month first */
    public List<Budget> findAll() {
        return query("SELECT category, month, limit_amount FROM budgets ORDER BY month DESC, category");
    }

    /** Deletes the budget; does nothing if it does not exist. */
    public void delete(Category category, YearMonth month) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM budgets WHERE category = ? AND month = ?")) {
            ps.setString(1, category.name());
            ps.setString(2, month.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete budget", e);
        }
    }

    private List<Budget> query(String sql, String... params) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Budget> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load budgets", e);
        }
    }

    private static Budget map(ResultSet rs) throws SQLException {
        return new Budget(Category.valueOf(rs.getString("category")),
                YearMonth.parse(rs.getString("month")),
                new BigDecimal(rs.getString("limit_amount")));
    }
}
