package sipoli.dao;

import sipoli.model.NotifikasiView;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Inbox milik user; tidak menampilkan notifikasi user lain. */
public class JdbcNotifikasiDao extends BaseJdbcDao<NotifikasiView> implements NotifikasiDao {

    @Override
    public List<NotifikasiView> daftar(Connection c, long userId) throws SQLException {
        return queryList(c, """
                SELECT id, tipe, judul, pesan, ref_tipe, ref_id, butuh_aksi,
                       aksi_selesai_at, dibaca_at, created_at
                  FROM inbox
                 WHERE user_id = ?
                 ORDER BY created_at DESC
                 LIMIT 30
                """, rs -> new NotifikasiView(
                rs.getLong("id"),
                rs.getString("tipe"),
                rs.getString("judul"),
                rs.getString("pesan"),
                str(rs, "ref_tipe"),
                longObj(rs, "ref_id"),
                rs.getBoolean("butuh_aksi"),
                instant(rs, "aksi_selesai_at") != null,
                instant(rs, "dibaca_at"),
                instant(rs, "created_at")), userId);
    }

    @Override
    public int bacaSemua(Connection c, long userId) throws SQLException {
        return execute(c,
                "UPDATE inbox SET dibaca_at = NOW() WHERE user_id = ? AND dibaca_at IS NULL",
                userId);
    }

    @Override
    public boolean tandaiDibaca(Connection c, long userId, long inboxId, boolean aksiSelesai)
            throws SQLException {
        String sql = aksiSelesai
                ? """
                  UPDATE inbox
                     SET dibaca_at = COALESCE(dibaca_at, NOW()), aksi_selesai_at = NOW()
                   WHERE id = ? AND user_id = ?
                  """
                : """
                  UPDATE inbox
                     SET dibaca_at = COALESCE(dibaca_at, NOW())
                   WHERE id = ? AND user_id = ?
                  """;
        return execute(c, sql, inboxId, userId) > 0;
    }
}
