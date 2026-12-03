package sipoli.dao;

import sipoli.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Set;

/** Implementasi autentikasi yang memanggil function lockout di database. */
public class JdbcAuthDao extends BaseJdbcDao<User> implements AuthDao {
    private static final Set<String> TABEL_PROFIL = Set.of("admin", "dokter", "pasien");

    @Override
    public Optional<User> findByUsername(Connection c, String username) throws SQLException {
        return queryOne(c, """
                SELECT id, username, password_hash, role, is_active, must_change_password,
                       failed_login_count, locked_until, last_login_at
                  FROM users WHERE username = ?
                """, this::mapUser, username);
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRole(rs.getString("role"));
        u.setActive(rs.getBoolean("is_active"));
        u.setMustChangePassword(rs.getBoolean("must_change_password"));
        u.setFailedLoginCount(rs.getInt("failed_login_count"));
        u.setLockedUntil(instant(rs, "locked_until"));
        u.setLastLoginAt(instant(rs, "last_login_at"));
        return u;
    }

    @Override
    public void loginGagal(Connection c, long userId) throws SQLException {
        call(c, "SELECT fn_login_gagal(?)", userId);
    }

    @Override
    public void loginBerhasil(Connection c, long userId) throws SQLException {
        call(c, "SELECT fn_login_berhasil(?)", userId);
    }

    @Override
    public void updatePassword(Connection c, long userId, String passwordHash) throws SQLException {
        execute(c, "UPDATE users SET password_hash = ?, must_change_password = FALSE WHERE id = ?",
                passwordHash, userId);
    }

    @Override
    public Optional<Long> findProfileId(Connection c, long userId, String tableName) throws SQLException {
        if (!TABEL_PROFIL.contains(tableName)) {
            throw new SQLException("Nama tabel profil tidak dikenal: " + tableName, "22023");
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id FROM " + tableName + " WHERE user_id = ? AND is_active = TRUE")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong(1)) : Optional.empty();
            }
        }
    }
}
