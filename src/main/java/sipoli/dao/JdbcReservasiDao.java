package sipoli.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;

/** Tulis data reservasi selalu melewati function/trigger database. */
public class JdbcReservasiDao extends BaseJdbcDao<Object> implements ReservasiDao {
    private static final Set<String> ALASAN_BATAL =
            Set.of("pasien", "tidak_konfirmasi", "jadwal_ditutup", "admin");

    @Override
    public void checkin(Connection c, long reservasiId, long adminId) throws SQLException {
        // Sama seperti ReservasiService.php: ambil data dari SELECT, kirim no_antrean = 0,
        // dan hanya check-in reservasi yang berstatus dikonfirmasi.
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO antrean (no_antrean, pasien_id, poli_id, jadwal_id, dokter_id,
                                     reservasi_id, admin_id)
                SELECT 0, r.pasien_id, j.poli_id, j.id, j.dokter_id, r.id, ?
                  FROM reservasi r
                  JOIN jadwal j ON j.id = r.jadwal_id
                 WHERE r.id = ? AND r.status = 'dikonfirmasi'
                RETURNING no_antrean
                """)) {
            ps.setObject(1, adminId > 0 ? adminId : null);
            ps.setLong(2, reservasiId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException(
                            "Reservasi tidak ditemukan atau belum dikonfirmasi.", "P0001");
                }
            }
        }

        execute(c, "UPDATE reservasi SET status = 'hadir' WHERE id = ? AND status = 'dikonfirmasi'",
                reservasiId);
    }

    @Override
    public void reschedule(Connection c, long reservasiId, long jadwalBaruId) throws SQLException {
        // Function menjaga: maksimal 1x, poli sama, kuota, dan jendela tanggal dari trigger.
        call(c, "SELECT fn_reschedule_reservasi(?, ?)", reservasiId, jadwalBaruId);
    }

    @Override
    public void batal(Connection c, long reservasiId, String alasan) throws SQLException {
        String alasanFinal = alasan == null || !ALASAN_BATAL.contains(alasan.trim())
                ? "admin" : alasan.trim();
        // Trigger fn_validasi_status_reservasi() yang mengisi dibatalkan_at.
        execute(c, """
                UPDATE reservasi
                   SET status = 'dibatalkan', alasan_batal = ?
                 WHERE id = ?
                """, alasanFinal, reservasiId);
        execute(c, """
                UPDATE antrean SET status = 'batal'
                 WHERE reservasi_id = ? AND status IN ('menunggu', 'diperiksa')
                """, reservasiId);
    }

    @Override
    public void batalWalkin(Connection c, long antreanId) throws SQLException {
        execute(c, """
                UPDATE antrean SET status = 'batal'
                 WHERE id = ? AND status IN ('menunggu', 'diperiksa')
                """, antreanId);
    }
}
