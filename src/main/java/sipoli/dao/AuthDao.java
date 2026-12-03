package sipoli.dao;

import sipoli.model.User;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public interface AuthDao {
    Optional<User> findByUsername(Connection connection, String username) throws SQLException;

    void loginGagal(Connection connection, long userId) throws SQLException;

    void loginBerhasil(Connection connection, long userId) throws SQLException;

    void updatePassword(Connection connection, long userId, String passwordHash) throws SQLException;

    Optional<Long> findProfileId(Connection connection, long userId, String tableName) throws SQLException;
}
