package fintrack.dao;

import java.util.List;
import java.util.Optional;

/**
 * Generic CRUD contract. Implementations wrap any SQLException
 * into {@link fintrack.exception.DataAccessException}.
 *
 * @param <T> entity type
 */
public interface Repository<T> {

    /** Inserts the entity and sets its generated id. */
    T save(T entity);

    void update(T entity);

    void delete(long id);

    Optional<T> findById(long id);

    List<T> findAll();
}
