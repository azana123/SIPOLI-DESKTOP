package sipoli.dao;

import sipoli.model.Obat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Perubahan stok memanggil fn_tambah_stok_obat / fn_ubah_stok (jalur tunggal database). */
public class JdbcObatDao extends BaseJdbcDao<Obat> implements ObatDao {
    private static final String KOLOM = """
            id, kode_obat, nama_obat, bentuk, satuan, stok, stok_minimum,
            tanggal_kadaluarsa, keterangan, is_active
            """;

    @Override
    public List<Obat> findAll(Connection c) throws SQLException {
        return queryList(c, "SELECT " + KOLOM + " FROM obat ORDER BY nama_obat", this::mapObat);
    }

    @Override
    public Optional<Obat> findById(Connection c, Long id) throws SQLException {
        return queryOne(c, "SELECT " + KOLOM + " FROM obat WHERE id = ?", this::mapObat, id);
    }

    private Obat mapObat(ResultSet rs) throws SQLException {
        Obat o = new Obat();
        o.setId(rs.getLong("id"));
        o.setKodeObat(rs.getString("kode_obat"));
        o.setNamaObat(rs.getString("nama_obat"));
        o.setBentuk(str(rs, "bentuk"));
        o.setSatuan(rs.getString("satuan"));
        o.setStok(rs.getInt("stok"));
        o.setStokMinimum(rs.getInt("stok_minimum"));
        o.setTanggalKadaluarsa(localDate(rs, "tanggal_kadaluarsa"));
        o.setKeterangan(str(rs, "keterangan"));
        o.setActive(rs.getBoolean("is_active"));
        return o;
    }

    @Override
    public void insert(Connection c, Obat o) throws SQLException {
        try (java.sql.PreparedStatement ps = c.prepareStatement("""
                INSERT INTO obat (kode_obat, nama_obat, bentuk, satuan, stok_minimum,
                                  tanggal_kadaluarsa, keterangan, is_active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """)) {
            bind(ps, o.getKodeObat(), o.getNamaObat(), o.getBentuk(), o.getSatuan(),
                    o.getStokMinimum(), o.getTanggalKadaluarsa(), o.getKeterangan(), o.isActive());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    o.setId(rs.getLong(1));
                }
            }
        }
    }

    @Override
    public void update(Connection c, Obat o) throws SQLException {
        // stok sengaja tidak di-update di sini.
        execute(c, """
                UPDATE obat
                   SET nama_obat = ?, bentuk = ?, satuan = ?, stok_minimum = ?,
                       tanggal_kadaluarsa = ?, keterangan = ?, is_active = ?
                 WHERE id = ?
                """, o.getNamaObat(), o.getBentuk(), o.getSatuan(), o.getStokMinimum(),
                o.getTanggalKadaluarsa(), o.getKeterangan(), o.isActive(), o.getId());
    }

    @Override
    public void delete(Connection c, Long id) throws SQLException {
        toggleActive(c, id, false);
    }

    @Override
    public List<Obat> perluPerhatian(Connection c) throws SQLException {
        return queryList(c, "SELECT id, kode_obat, nama_obat, stok, stok_minimum, alasan "
                + "FROM v_obat_perlu_perhatian ORDER BY nama_obat", rs -> {
            Obat o = new Obat();
            o.setId(rs.getLong("id"));
            o.setKodeObat(rs.getString("kode_obat"));
            o.setNamaObat(rs.getString("nama_obat"));
            o.setStok(rs.getInt("stok"));
            o.setStokMinimum(rs.getInt("stok_minimum"));
            o.setKeterangan(rs.getString("alasan"));
            return o;
        });
    }

    @Override
    public void create(Connection c, Obat o, long adminId, int stokAwal) throws SQLException {
        insert(c, o);
        if (stokAwal > 0) {
            tambahStok(c, o.getId(), stokAwal, adminId, "Stok awal obat baru");
        }
    }

    @Override
    public void tambahStok(Connection c, long obatId, int jumlah, long adminId, String keterangan)
            throws SQLException {
        call(c, "SELECT fn_tambah_stok_obat(?, ?, ?, ?)", obatId, jumlah, adminId, keterangan);
    }

    @Override
    public void kurangStok(Connection c, long obatId, int jumlah, long adminId, String keterangan)
            throws SQLException {
        call(c, "SELECT fn_ubah_stok(?, ?, NULL::bigint, ?, ?)", obatId, -jumlah, adminId, keterangan);
    }

    @Override
    public void toggleActive(Connection c, long obatId, boolean active) throws SQLException {
        execute(c, "UPDATE obat SET is_active = ? WHERE id = ?", active, obatId);
    }
}
