package sipoli.dao;

import sipoli.model.Jadwal;
import sipoli.model.JadwalView;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** Implementasi jadwal. Validasi kuota & bentrok dokter tetap ditangani trigger database. */
public class JdbcJadwalDao extends BaseJdbcDao<Jadwal> implements JadwalDao {
    @Override
    public List<Jadwal> findAll(Connection c) throws SQLException {
        return queryList(c, """
                SELECT id, poli_id, dokter_id, tanggal, jam_mulai, jam_selesai,
                       kuota, status, dipublikasi
                  FROM jadwal
                 WHERE tanggal BETWEEN fn_today() AND fn_today() + 7
                 ORDER BY tanggal, jam_mulai
                """, this::mapJadwal);
    }

    @Override
    public Optional<Jadwal> findById(Connection c, Long id) throws SQLException {
        return queryOne(c, """
                SELECT id, poli_id, dokter_id, tanggal, jam_mulai, jam_selesai,
                       kuota, status, dipublikasi
                  FROM jadwal WHERE id = ?
                """, this::mapJadwal, id);
    }

    private Jadwal mapJadwal(ResultSet rs) throws SQLException {
        Jadwal j = new Jadwal();
        j.setId(rs.getLong("id"));
        j.setPoliId(rs.getInt("poli_id"));
        j.setDokterId(longObj(rs, "dokter_id"));
        j.setTanggal(localDate(rs, "tanggal"));
        j.setJamMulai(localTime(rs, "jam_mulai"));
        j.setJamSelesai(localTime(rs, "jam_selesai"));
        j.setKuota(intObj(rs, "kuota"));
        j.setStatus(rs.getString("status"));
        j.setDipublikasi(rs.getBoolean("dipublikasi"));
        return j;
    }

    @Override
    public void insert(Connection c, Jadwal j) throws SQLException {
        try (java.sql.PreparedStatement ps = c.prepareStatement("""
                INSERT INTO jadwal (poli_id, dokter_id, tanggal, jam_mulai, jam_selesai, kuota, status, dipublikasi)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """)) {
            bind(ps, j.getPoliId(), j.getDokterId(), j.getTanggal(), j.getJamMulai(),
                    j.getJamSelesai(), j.getKuota(), j.getStatus(), j.isDipublikasi());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    j.setId(rs.getLong(1));
                }
            }
        }
    }

    @Override
    public void update(Connection c, Jadwal j) throws SQLException {
        execute(c, """
                UPDATE jadwal
                   SET poli_id = ?, dokter_id = ?, tanggal = ?, jam_mulai = ?, jam_selesai = ?,
                       kuota = ?, dipublikasi = ?
                 WHERE id = ?
                """, j.getPoliId(), j.getDokterId(), j.getTanggal(), j.getJamMulai(),
                j.getJamSelesai(), j.getKuota(), j.isDipublikasi(), j.getId());
    }

    @Override
    public void delete(Connection c, Long id) throws SQLException {
        // Soft delete: trigger fn_jadwal_ditutup() membatalkan reservasi & mengirim notifikasi.
        tutup(c, id);
    }

    @Override
    public void tutup(Connection c, long id) throws SQLException {
        execute(c, "UPDATE jadwal SET status = 'tutup', dipublikasi = FALSE WHERE id = ?", id);
    }

    @Override
    public String statusEfektif(Connection c, String status, LocalDate tanggal,
                                LocalTime jamSelesai) throws SQLException {
        return queryOne(c, "SELECT fn_status_efektif_jadwal(?, ?, ?)",
                rs -> rs.getString(1), status, tanggal, jamSelesai).orElse(null);
    }

    @Override
    public List<JadwalView> findView(Connection c) throws SQLException {
        return queryList(c, """
                SELECT j.id, j.poli_id, j.dokter_id, po.nama AS poli, d.nama AS dokter,
                       j.tanggal, j.jam_mulai, j.jam_selesai,
                       j.kuota,
                       (SELECT COUNT(*)::int FROM reservasi r
                         WHERE r.jadwal_id = j.id AND r.status <> 'dibatalkan') AS terpakai,
                       j.status,
                       fn_status_efektif_jadwal(j.status, j.tanggal, j.jam_selesai) AS status_efektif,
                       j.dipublikasi
                  FROM jadwal j
                  JOIN poli po ON po.id = j.poli_id
                  LEFT JOIN dokter d ON d.id = j.dokter_id
                 WHERE j.tanggal BETWEEN fn_today() AND fn_today() + 7
                 ORDER BY j.tanggal, j.jam_mulai
                """, rs -> new JadwalView(
                rs.getLong("id"),
                rs.getInt("poli_id"),
                longObj(rs, "dokter_id"),
                rs.getString("poli"),
                str(rs, "dokter"),
                localDate(rs, "tanggal"),
                localTime(rs, "jam_mulai"),
                localTime(rs, "jam_selesai"),
                intObj(rs, "kuota"),
                rs.getInt("terpakai"),
                rs.getString("status"),
                rs.getString("status_efektif"),
                rs.getBoolean("dipublikasi")));
    }
}
