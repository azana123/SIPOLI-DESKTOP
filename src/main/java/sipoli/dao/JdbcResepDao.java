package sipoli.dao;

import sipoli.model.HasilPenyerahan;
import sipoli.model.PengaturanKlinik;
import sipoli.model.ResepDetailView;
import sipoli.model.ResepItemView;
import sipoli.model.ResepView;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

//  Implementasi apotek
public class JdbcResepDao extends BaseJdbcDao<ResepView> implements ResepDao {

    @Override
    public List<ResepView> daftar(Connection c) throws SQLException {
        return queryList(c, """
                SELECT po.id AS permintaan_id,
                       concat('RSP-', lpad(po.id::text, 3, '0')) AS kode_resep,
                       po.status, po.created_at, po.waktu_diserahkan,
                       ps.nama AS nama_pasien, ps.nim_nip, d.nama AS nama_dokter,
                       (SELECT COUNT(*)::int FROM resep_obat ro
                         WHERE ro.pemeriksaan_id = pm.id) AS jumlah_obat,
                       (SELECT COUNT(*)::int FROM resep_obat ro
                         WHERE ro.pemeriksaan_id = pm.id
                           AND ro.status_item IN ('perlu_luar', 'ditebus_luar')) AS jumlah_luar
                  FROM permintaan_obat po
                  JOIN pemeriksaan pm ON pm.id = po.pemeriksaan_id
                  JOIN pasien ps ON ps.id = pm.pasien_id
                  JOIN dokter d ON d.id = pm.dokter_id
                 WHERE pm.tanggal = fn_today() AND po.status <> 'dibatalkan'
                 ORDER BY CASE po.status
                            WHEN 'menunggu' THEN 1
                            WHEN 'disiapkan' THEN 2
                            WHEN 'diserahkan' THEN 3
                            ELSE 4
                          END, po.created_at DESC
                """, rs -> new ResepView(
                rs.getLong("permintaan_id"),
                rs.getString("kode_resep"),
                rs.getString("status"),
                instant(rs, "created_at"),
                instant(rs, "waktu_diserahkan"),
                rs.getString("nama_pasien"),
                str(rs, "nim_nip"),
                rs.getString("nama_dokter"),
                rs.getInt("jumlah_obat"),
                rs.getInt("jumlah_luar")));
    }

    @Override
    public Optional<ResepDetailView> detail(Connection c, long permintaanId) throws SQLException {
        Optional<ResepDetailView> header = queryOne(c, """
                SELECT po.id AS permintaan_id,
                       concat('RSP-', lpad(po.id::text, 3, '0')) AS kode_resep,
                       po.status,
                       po.catatan AS catatan_apotek,
                       po.created_at,
                       po.waktu_diserahkan,
                       po.dicetak_at,
                       po.jumlah_cetak,
                       adm.nama AS nama_admin,
                       pm.id AS pemeriksaan_id,
                       pm.tanggal,
                       pm.data_pemeriksaan->>'diagnosa' AS diagnosa,
                       pm.data_pemeriksaan->>'catatan' AS catatan_dokter,
                       ps.id AS pasien_id,
                       ps.nama AS nama_pasien,
                       ps.nim_nip,
                       ps.riwayat_alergi,
                       d.nama AS nama_dokter,
                       d.no_str,
                       pol.nama AS nama_poli
                  FROM permintaan_obat po
                  JOIN pemeriksaan pm ON pm.id = po.pemeriksaan_id
                  JOIN pasien ps ON ps.id = pm.pasien_id
                  JOIN dokter d ON d.id = pm.dokter_id
                  JOIN poli pol ON pol.id = pm.poli_id
                  LEFT JOIN admin adm ON adm.id = po.diproses_oleh
                 WHERE po.id = ?
                """, rs -> new ResepDetailView(
                rs.getLong("permintaan_id"),
                rs.getString("kode_resep"),
                rs.getString("status"),
                instant(rs, "created_at"),
                instant(rs, "waktu_diserahkan"),
                instant(rs, "dicetak_at"),
                rs.getInt("jumlah_cetak"),
                str(rs, "nama_admin"),
                rs.getLong("pemeriksaan_id"),
                localDate(rs, "tanggal"),
                str(rs, "diagnosa"),
                str(rs, "catatan_dokter"),
                rs.getLong("pasien_id"),
                rs.getString("nama_pasien"),
                str(rs, "nim_nip"),
                str(rs, "riwayat_alergi"),
                rs.getString("nama_dokter"),
                str(rs, "no_str"),
                rs.getString("nama_poli"),
                str(rs, "catatan_apotek"),
                List.of()), permintaanId);

        if (header.isEmpty()) {
            return Optional.empty();
        }
        List<ResepItemView> items = queryList(c, """
                SELECT ro.id AS resep_obat_id,
                       ro.pemeriksaan_id,
                       ro.jumlah,
                       ro.aturan_pakai,
                       ro.obat_id,
                       ro.status_item,
                       ro.stok_dipotong,
                       ro.diproses_at,
                       o.kode_obat,
                       o.nama_obat,
                       o.satuan,
                       o.bentuk,
                       o.stok AS stok_saat_ini,
                       COALESCE(o.nama_obat, ro.nama_obat_luar) AS nama_item,
                       COALESCE(o.satuan, ro.satuan_luar, '-') AS satuan_item,
                       COALESCE(o.bentuk, 'Obat luar') AS bentuk_item,
                       CASE
                           WHEN ro.obat_id IS NULL THEN 'obat_luar'
                           WHEN o.id IS NULL THEN 'tidak_ditemukan'
                           WHEN NOT o.is_active THEN 'nonaktif'
                           WHEN o.tanggal_kadaluarsa IS NOT NULL AND o.tanggal_kadaluarsa < fn_today() THEN 'kadaluarsa'
                           WHEN o.stok <= 0 THEN 'habis'
                           WHEN o.stok < ro.jumlah THEN 'kurang'
                           ELSE 'tersedia'
                       END AS ketersediaan
                  FROM resep_obat ro
                  LEFT JOIN obat o ON o.id = ro.obat_id
                 WHERE ro.pemeriksaan_id = ?
                 ORDER BY ro.id ASC
                """, this::mapItem, header.get().pemeriksaanId());

        return Optional.of(header.get().withItems(items));
    }

    private ResepItemView mapItem(ResultSet rs) throws SQLException {
        return new ResepItemView(
                rs.getLong("resep_obat_id"),
                rs.getLong("pemeriksaan_id"),
                longObj(rs, "obat_id"),
                str(rs, "kode_obat"),
                rs.getString("nama_item"),
                rs.getString("satuan_item"),
                rs.getString("bentuk_item"),
                rs.getInt("jumlah"),
                str(rs, "aturan_pakai"),
                rs.getString("status_item"),
                rs.getBoolean("stok_dipotong"),
                intObj(rs, "stok_saat_ini"),
                rs.getString("ketersediaan"),
                instant(rs, "diproses_at"));
    }

    @Override
    public void updateStatus(Connection c, long permintaanId, String statusBaru,
                             String catatan, long adminId) throws SQLException {
        StatusLama lama = kunciPermintaan(c, permintaanId);
        if (lama.status().equals("diserahkan") || lama.status().equals("dibatalkan")) {
            throw new SQLException(
                    "Resep yang sudah selesai atau dibatalkan tidak dapat diubah lagi.", "P0001");
        }

        execute(c, """
                UPDATE permintaan_obat
                   SET status = ?,
                       diproses_oleh = COALESCE(?, diproses_oleh),
                       catatan = COALESCE(NULLIF(?, ''), catatan)
                 WHERE id = ?
                """, statusBaru, adminId > 0 ? adminId : null,
                catatan == null ? "" : catatan, permintaanId);

        if ("dibatalkan".equals(statusBaru)) {
            // Belum ada stok yang dipotong sebelum penyerahan, jadi pembatalan
            // cukup menandai item yang masih menunggu.
            execute(c, """
                    UPDATE resep_obat
                       SET status_item = 'dibatalkan',
                           diproses_at = NOW(),
                           diproses_oleh = ?
                     WHERE pemeriksaan_id = ?
                       AND status_item = 'menunggu'
                    """, adminId > 0 ? adminId : null, lama.pemeriksaanId());
        }

        execute(c, """
                UPDATE inbox
                   SET dibaca_at = COALESCE(dibaca_at, NOW()),
                       aksi_selesai_at = CASE WHEN ? IN ('diserahkan', 'dibatalkan')
                                              THEN NOW() ELSE aksi_selesai_at END
                 WHERE tipe = 'permintaan_obat' AND ref_tipe = 'permintaan_obat'
                   AND ref_id = ?
                """, statusBaru, permintaanId);
    }

    @Override
    public HasilPenyerahan prosesPenyerahan(Connection c, long permintaanId,
                                            Set<Long> serahkanIds, String catatan, long adminId)
            throws SQLException {
        StatusLama req = kunciPermintaan(c, permintaanId);
        if (req.status().equals("diserahkan") || req.status().equals("dibatalkan")) {
            throw new SQLException("Resep ini sudah selesai atau dibatalkan.", "P0001");
        }

        List<ItemStatus> items = queryList(c, """
                SELECT id, status_item
                  FROM resep_obat
                 WHERE pemeriksaan_id = ?
                 ORDER BY id ASC
                 FOR UPDATE
                """, rs -> new ItemStatus(rs.getLong("id"), rs.getString("status_item")),
                req.pemeriksaanId());
        if (items.isEmpty()) {
            throw new SQLException("Resep ini tidak memiliki item obat.", "P0001");
        }

        Set<Long> dipilih = serahkanIds == null ? Set.of() : serahkanIds;
        Set<Long> idItem = new HashSet<>();
        for (ItemStatus item : items) {
            idItem.add(item.id());
        }
        for (Long rid : dipilih) {
            if (!idItem.contains(rid)) {
                throw new SQLException(
                        "Ada item resep yang tidak termasuk dalam permintaan ini.", "P0001");
            }
        }

        for (ItemStatus item : items) {
            if ("dibatalkan".equals(item.status())) {
                continue;
            }
            call(c, "SELECT fn_proses_resep_item(?, ?, ?)",
                    item.id(), dipilih.contains(item.id()), adminId);
        }

        execute(c, """
                UPDATE permintaan_obat
                   SET status = 'diserahkan',
                       diproses_oleh = ?,
                       waktu_diserahkan = NOW(),
                       catatan = COALESCE(NULLIF(?, ''), catatan)
                 WHERE id = ?
                """, adminId, catatan == null ? "" : catatan, permintaanId);

        execute(c, """
                UPDATE inbox
                   SET dibaca_at = COALESCE(dibaca_at, NOW()),
                       aksi_selesai_at = COALESCE(aksi_selesai_at, NOW())
                 WHERE tipe = 'permintaan_obat' AND ref_tipe = 'permintaan_obat'
                   AND ref_id = ?
                """, permintaanId);

        int[] hitung = queryOne(c, """
                SELECT COUNT(*) FILTER (WHERE status_item = 'diserahkan')::int AS diserahkan,
                       COUNT(*) FILTER (WHERE status_item = 'perlu_luar')::int AS perlu_luar
                  FROM resep_obat
                 WHERE pemeriksaan_id = ?
                """, rs -> new int[]{rs.getInt("diserahkan"), rs.getInt("perlu_luar")},
                req.pemeriksaanId()).orElse(new int[]{0, 0});

        return new HasilPenyerahan(hitung[0], hitung[1]);
    }

    @Override
    public void catatCetak(Connection c, long permintaanId, long adminId) throws SQLException {
        StatusLama req = kunciPermintaan(c, permintaanId);
        int jumlah = queryOne(c, """
                SELECT COUNT(*)::int AS jumlah
                  FROM resep_obat
                 WHERE pemeriksaan_id = ?
                   AND status_item IN ('perlu_luar', 'ditebus_luar')
                """, rs -> rs.getInt("jumlah"), req.pemeriksaanId()).orElse(0);
        if (jumlah <= 0) {
            throw new SQLException(
                    "Tidak ada obat luar yang perlu dicetak pada resep ini.", "P0001");
        }

        execute(c, """
                UPDATE permintaan_obat
                   SET dicetak_at = NOW(),
                       dicetak_oleh = ?,
                       jumlah_cetak = jumlah_cetak + 1
                 WHERE id = ?
                """, adminId, permintaanId);
    }

    @Override
    public PengaturanKlinik pengaturanKlinik(Connection c) throws SQLException {
        List<String[]> baris = queryList(c,
                "SELECT kunci, nilai FROM pengaturan_klinik",
                rs -> new String[]{rs.getString("kunci"), rs.getString("nilai")});
        Map<String, String> nilai = new HashMap<>();
        for (String[] item : baris) {
            nilai.put(item[0], item[1]);
        }
        return new PengaturanKlinik(
                nilai.getOrDefault("nama_klinik", "Klinik"),
                nilai.getOrDefault("alamat_klinik", ""),
                nilai.getOrDefault("telepon_klinik", ""),
                nilai.getOrDefault("email_klinik", ""),
                nilai.getOrDefault("kota_klinik", ""),
                nilai.getOrDefault("catatan_klinik", ""));
    }

    private StatusLama kunciPermintaan(Connection c, long permintaanId) throws SQLException {
        return queryOne(c, """
                SELECT status, pemeriksaan_id
                  FROM permintaan_obat
                 WHERE id = ?
                 FOR UPDATE
                """, rs -> new StatusLama(rs.getString("status"), rs.getLong("pemeriksaan_id")),
                permintaanId).orElseThrow(
                () -> new SQLException("Data permintaan resep tidak ditemukan.", "P0001"));
    }

    private record StatusLama(String status, long pemeriksaanId) { }

    private record ItemStatus(long id, String status) { }
}
