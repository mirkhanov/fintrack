package fintrack.dao;

import fintrack.exception.DataAccessException;
import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** SQLite storage for transactions. Amounts are stored as TEXT so BigDecimal never loses precision. */
public class TransactionDao implements Repository<Transaction> {

    private static final String COLUMNS = "id, type, amount, category, date, description";

    private final DatabaseManager db;

    public TransactionDao(DatabaseManager db) {
        this.db = db;
    }

    /** Inserts the transaction and sets the generated id on it. */
    @Override
    public Transaction save(Transaction t) {
        String sql = "INSERT INTO transactions (type, amount, category, date, description) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, t);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException("No id generated for transaction");
                }
                t.setId(keys.getLong(1));
            }
            return t;
        } catch (SQLException e) {
            throw new DataAccessException("Could not save transaction", e);
        }
    }

    /** @throws DataAccessException if no transaction has this id */
    @Override
    public void update(Transaction t) {
        String sql = "UPDATE transactions SET type = ?, amount = ?, category = ?, date = ?, description = ? WHERE id = ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            bind(ps, t);
            ps.setLong(6, t.getId());
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("Transaction " + t.getId() + " not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not update transaction " + t.getId(), e);
        }
    }

    /** @throws DataAccessException if no transaction has this id */
    @Override
    public void delete(long id) {
        try (PreparedStatement ps = connection().prepareStatement("DELETE FROM transactions WHERE id = ?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("Transaction " + id + " not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete transaction " + id, e);
        }
    }

    @Override
    public Optional<Transaction> findById(long id) {
        try (PreparedStatement ps = connection().prepareStatement("SELECT " + COLUMNS + " FROM transactions WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load transaction " + id, e);
        }
    }

    /** @return all transactions, newest first */
    @Override
    public List<Transaction> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM transactions ORDER BY date DESC, id DESC";
        try (PreparedStatement ps = connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Transaction> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load transactions", e);
        }
    }

    private Connection connection() {
        return db.getConnection();
    }

    private static void bind(PreparedStatement ps, Transaction t) throws SQLException {
        ps.setString(1, t.getType().name());
        ps.setString(2, t.getAmount().toPlainString());
        ps.setString(3, t.getCategory().name());
        ps.setString(4, t.getDate().toString());
        ps.setString(5, t.getDescription());
    }

    private static Transaction map(ResultSet rs) throws SQLException {
        return TransactionFactory.create(
                TransactionType.valueOf(rs.getString("type")),
                rs.getLong("id"),
                new BigDecimal(rs.getString("amount")),
                Category.valueOf(rs.getString("category")),
                LocalDate.parse(rs.getString("date")),
                rs.getString("description"));
    }
}
