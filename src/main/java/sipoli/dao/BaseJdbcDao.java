package sipoli.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Template method untuk query JDBC berulang. Turunan hanya perlu SQL + RowMapper. */
public abstract class BaseJdbcDao<T> {
    @FunctionalInterface
    public interface RowMapper<R> {
        R map(ResultSet rs) throws SQLException;
    }

    protected static <R> List<R> queryList(Connection c, String sql, RowMapper<R> mapper, Object... params)
            throws SQLException {
        List<R> hasil = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapper.map(rs));
                }
            }
        }
        return hasil;
    }

    protected static <R> Optional<R> queryOne(Connection c, String sql, RowMapper<R> mapper, Object... params)
            throws SQLException {
        List<R> hasil = queryList(c, sql, mapper, params);
        return hasil.isEmpty() ? Optional.empty() : Optional.of(hasil.get(0));
    }

    protected static int execute(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    /** Untuk SELECT fn_nama(...): function dipanggil, hasilnya tidak dipakai. */
    protected static void call(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            ps.execute();
        }
    }

    protected static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    protected static String str(ResultSet rs, String kolom) throws SQLException {
        String v = rs.getString(kolom);
        return rs.wasNull() ? null : v;
    }

    protected static Integer intObj(ResultSet rs, String kolom) throws SQLException {
        int v = rs.getInt(kolom);
        return rs.wasNull() ? null : v;
    }

    protected static Long longObj(ResultSet rs, String kolom) throws SQLException {
        long v = rs.getLong(kolom);
        return rs.wasNull() ? null : v;
    }

    protected static LocalDate localDate(ResultSet rs, String kolom) throws SQLException {
        java.sql.Date v = rs.getDate(kolom);
        return v == null ? null : v.toLocalDate();
    }

    protected static LocalTime localTime(ResultSet rs, String kolom) throws SQLException {
        Time v = rs.getTime(kolom);
        return v == null ? null : v.toLocalTime();
    }

    protected static Instant instant(ResultSet rs, String kolom) throws SQLException {
        Timestamp v = rs.getTimestamp(kolom);
        return v == null ? null : v.toInstant();
    }
}
