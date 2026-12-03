package sipoli.config;

import sipoli.util.DbException;
import sipoli.util.SqlWork;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/** Factory koneksi dan helper transaksi. Satu instance konfigurasi untuk seluruh aplikasi. */
public final class Database {
    private static DatabaseConfig config = DatabaseConfig.defaults();

    private Database() { }

    public static void init(DatabaseConfig newConfig) {
        config = newConfig;
    }

    public static DatabaseConfig config() {
        return config;
    }

    public static Connection getConnection() throws DbException {
        try {
            return DriverManager.getConnection(config.jdbcUrl(), config.user(), config.password());
        } catch (SQLException e) {
            throw DbException.from(e);
        }
    }

    public static <T> T inTransaction(SqlWork<T> work) throws DbException {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            T hasil = work.run(connection);
            connection.commit();
            return hasil;
        } catch (Exception e) {
            rollbackQuietly(connection);
            throw wrap(e);
        } finally {
            closeQuietly(connection);
        }
    }

    /** Versi dengan konteks audit: fn_audit() membaca set_config('app.user_id', ...). */
    public static <T> T inTransaction(long auditUserId, SqlWork<T> work) throws DbException {
        return inTransaction(connection -> {
            setAuditUser(connection, auditUserId);
            return work.run(connection);
        });
    }

    public static void setAuditUser(Connection connection, long userId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT set_config('app.user_id', ?, true)")) {
            ps.setString(1, String.valueOf(userId));
            ps.execute();
        }
    }

    /** Tanggal hari ini menurut WIB. Jangan pakai LocalDate.now() (server bisa UTC). */
    public static LocalDate today(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT fn_today()");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                Date d = rs.getDate(1);
                return d != null ? d.toLocalDate() : null;
            }
            return null;
        }
    }

    private static DbException wrap(Exception e) throws DbException {
        if (e instanceof DbException de) {
            return de;
        }
        if (e instanceof SQLException se) {
            return DbException.from(se);
        }
        return new DbException("Terjadi kesalahan pada aplikasi: " + e.getMessage(), e);
    }

    private static void rollbackQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed()) {
                connection.rollback();
            }
        } catch (SQLException ignored) {
            // sudah di-log oleh driver; jangan timpa exception utama
        }
    }

    public static void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception ignored) {
            // best effort
        }
    }
}
