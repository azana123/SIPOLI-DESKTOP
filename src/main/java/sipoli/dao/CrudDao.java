package sipoli.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak CRUD generik untuk seluruh modul.
 * Connection dikirim explicit supaya satu transaksi bisa dipakai banyak DAO.
 */
public interface CrudDao<T, ID> {
    List<T> findAll(Connection connection) throws SQLException;

    Optional<T> findById(Connection connection, ID id) throws SQLException;

    void insert(Connection connection, T entity) throws SQLException;

    void update(Connection connection, T entity) throws SQLException;

    void delete(Connection connection, ID id) throws SQLException;
}
