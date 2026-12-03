package sipoli.util;

import java.sql.SQLException;

/**
 * Satu tempat penerjemahan error database ke pesan pengguna.
 * Mirror dari {@code api/_response.php} pada project PHP.
 */
public class DbException extends Exception {
    private final String sqlState;
    private final String userMessage;

    public DbException(String userMessage) {
        this(userMessage, null, null);
    }

    public DbException(String userMessage, Throwable cause) {
        this(userMessage, null, cause);
    }

    public DbException(String userMessage, String sqlState, Throwable cause) {
        super(userMessage, cause);
        this.userMessage = userMessage;
        this.sqlState = sqlState;
    }

    public static DbException from(SQLException e) {
        String state = String.valueOf(e.getSQLState());
        String raw = String.valueOf(e.getMessage());
        return switch (state) {
            case "P0001" -> new DbException(pesanTrigger(raw), state, e);
            case "23505" -> new DbException("Data yang sama sudah terdaftar.", state, e);
            case "23514", "23503", "22007" ->
                    new DbException("Nilai yang dikirim tidak memenuhi aturan data.", state, e);
            default -> new DbException("Terjadi kendala saat mengakses database.", state, e);
        };
    }

    /** Ambil pesan RAISE EXCEPTION PostgreSQL, buang CONTEXT di baris berikutnya. */
    static String pesanTrigger(String raw) {
        int start = raw.indexOf("ERROR:");
        String pesan = start >= 0 ? raw.substring(start + "ERROR:".length()) : raw;
        pesan = pesan.trim();
        int barisBaru = pesan.indexOf('\n');
        if (barisBaru >= 0) {
            pesan = pesan.substring(0, barisBaru);
        }
        return pesan.trim();
    }

    public String getSqlState() { return sqlState; }

    public String getUserMessage() { return userMessage; }
}
