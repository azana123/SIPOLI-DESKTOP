package sipoli.dao;

import sipoli.model.Admin;
import sipoli.model.AdminView;
import sipoli.model.DataCivitas;
import sipoli.model.Dokter;
import sipoli.model.DokterView;
import sipoli.model.Pasien;
import sipoli.model.Poli;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Implementasi Datamaster.
 *
 * Pasien baru dibuat minimal lalu trigger {@code trg_validasi_civitas}
 * mengisi nama/jenis kelamin/tanggal lahir/status dari {@code data_civitas},
 * sama seperti alur PHP. Password dokter/admin sudah berupa hash bcrypt
 */
public class JdbcDatamasterDao extends BaseJdbcDao<Pasien> implements DatamasterDao {
    private static final String KOLOM_PASIEN = """
            id, user_id, nim_nip, nama, jenis_kelamin, tanggal_lahir, no_hp,
            status_civitas, golongan_darah, riwayat_alergi, is_active
            """;

    // ---------------------------------------------------------------- pasien

    @Override
    public List<Pasien> findPasien(Connection c) throws SQLException {
        return queryList(c, "SELECT " + KOLOM_PASIEN + " FROM pasien ORDER BY nama, nim_nip",
                this::mapPasien);
    }

    private Pasien mapPasien(ResultSet rs) throws SQLException {
        Pasien p = new Pasien();
        p.setId(rs.getLong("id"));
        p.setUserId(longObj(rs, "user_id"));
        p.setNimNip(rs.getString("nim_nip"));
        p.setNama(rs.getString("nama"));
        p.setJenisKelamin(rs.getString("jenis_kelamin").charAt(0));
        p.setTanggalLahir(localDate(rs, "tanggal_lahir"));
        p.setNoHp(str(rs, "no_hp"));
        p.setStatusCivitas(rs.getString("status_civitas"));
        p.setGolonganDarah(str(rs, "golongan_darah"));
        p.setRiwayatAlergi(str(rs, "riwayat_alergi"));
        p.setActive(rs.getBoolean("is_active"));
        return p;
    }

    @Override
    public void insertPasien(Connection c, Pasien p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO pasien (nim_nip, nama, jenis_kelamin, tanggal_lahir, status_civitas,
                                    no_hp, golongan_darah, riwayat_alergi)
                VALUES (?, '-', 'L', CURRENT_DATE, 'mahasiswa', ?, ?, ?)
                RETURNING id, nama, jenis_kelamin, tanggal_lahir, status_civitas
                """)) {
            bind(ps, p.getNimNip(), p.getNoHp(), p.getGolonganDarah(), p.getRiwayatAlergi());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p.setId(rs.getLong("id"));
                    p.setNama(rs.getString("nama"));
                    p.setJenisKelamin(rs.getString("jenis_kelamin").charAt(0));
                    p.setTanggalLahir(localDate(rs, "tanggal_lahir"));
                    p.setStatusCivitas(rs.getString("status_civitas"));
                }
            }
        }
    }

    @Override
    public void updatePasien(Connection c, Pasien p) throws SQLException {
        execute(c, "UPDATE pasien SET no_hp = ?, golongan_darah = ?, riwayat_alergi = ? WHERE id = ?",
                p.getNoHp(), p.getGolonganDarah(), p.getRiwayatAlergi(), p.getId());
    }

    // ---------------------------------------------------------------- dokter

    @Override
    public List<DokterView> findDokter(Connection c) throws SQLException {
        return queryList(c, """
                SELECT d.id, d.user_id, u.username, d.nama, d.poli_id, p.nama AS poli,
                       d.profesi, d.no_str, d.no_hp, u.email, u.email_verified_at, d.is_active
                  FROM dokter d
                  JOIN users u ON u.id = d.user_id
                  JOIN poli p ON p.id = d.poli_id
                 ORDER BY d.nama
                """, rs -> new DokterView(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("username"),
                rs.getString("nama"),
                rs.getInt("poli_id"),
                rs.getString("poli"),
                rs.getString("profesi"),
                str(rs, "no_str"),
                str(rs, "no_hp"),
                str(rs, "email"),
                rs.getTimestamp("email_verified_at") != null,
                rs.getBoolean("is_active")));
    }

    @Override
    public Optional<Long> findUserIdDokter(Connection c, long dokterId) throws SQLException {
        return queryOne(c, "SELECT user_id FROM dokter WHERE id = ?",
                rs -> rs.getLong("user_id"), dokterId);
    }

    @Override
    public void insertDokter(Connection c, Dokter d, String username, String passwordHash)
            throws SQLException {
        long userId = insertUser(c, username, passwordHash, d.getEmail(), "dokter");
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO dokter (user_id, poli_id, nama, no_str, no_hp, profesi, is_active)
                VALUES (?, ?, ?, ?, ?, ?, TRUE)
                RETURNING id
                """)) {
            bind(ps, userId, d.getPoliId(), d.getNama(), d.getNoStr(), d.getNoHp(), d.getProfesi());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    d.setId(rs.getLong(1));
                }
            }
        }
        d.setUserId(userId);
    }

    @Override
    public void updateDokter(Connection c, Dokter d, String username, String passwordHash)
            throws SQLException {
        long userId = findUserIdDokter(c, d.getId())
                .orElseThrow(() -> new SQLException("Akun dokter tidak ditemukan.", "P0002"));
        updateAkun(c, userId, username, passwordHash, d.getEmail());
        execute(c, """
                UPDATE dokter
                   SET poli_id = ?, nama = ?, no_str = ?, no_hp = ?, profesi = ?
                 WHERE id = ?
                """, d.getPoliId(), d.getNama(), d.getNoStr(), d.getNoHp(), d.getProfesi(), d.getId());
    }

    // ------------------------------------------------------------------ poli

    @Override
    public List<Poli> findPoli(Connection c) throws SQLException {
        return queryList(c, """
                SELECT id, nama, butuh_reservasi, kuota_harian, durasi_menit
                  FROM poli ORDER BY nama
                """, rs -> {
            Poli p = new Poli();
            p.setId(rs.getInt("id"));
            p.setNama(rs.getString("nama"));
            p.setButuhReservasi(rs.getBoolean("butuh_reservasi"));
            p.setKuotaHarian(intObj(rs, "kuota_harian"));
            p.setDurasiMenit(intObj(rs, "durasi_menit"));
            return p;
        });
    }

    @Override
    public void insertPoli(Connection c, Poli p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO poli (nama, butuh_reservasi, kuota_harian, durasi_menit)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """)) {
            bind(ps, p.getNama(), p.isButuhReservasi(), p.getKuotaHarian(), p.getDurasiMenit());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p.setId(rs.getInt(1));
                }
            }
        }
    }

    @Override
    public void updatePoli(Connection c, Poli p) throws SQLException {
        execute(c, """
                UPDATE poli
                   SET nama = ?, butuh_reservasi = ?, kuota_harian = ?, durasi_menit = ?
                 WHERE id = ?
                """, p.getNama(), p.isButuhReservasi(), p.getKuotaHarian(), p.getDurasiMenit(), p.getId());
    }

    // ----------------------------------------------------------------- admin

    @Override
    public List<AdminView> findAdmin(Connection c) throws SQLException {
        return queryList(c, """
                SELECT a.id, a.user_id, u.username, a.nama, a.nim_nip, a.is_super, a.no_hp,
                       u.email, u.email_verified_at, a.is_active
                  FROM admin a
                  JOIN users u ON u.id = a.user_id
                 ORDER BY a.nama
                """, rs -> new AdminView(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("username"),
                rs.getString("nama"),
                str(rs, "nim_nip"),
                rs.getBoolean("is_super"),
                str(rs, "no_hp"),
                str(rs, "email"),
                rs.getTimestamp("email_verified_at") != null,
                rs.getBoolean("is_active")));
    }

    @Override
    public Optional<Long> findUserIdAdmin(Connection c, long adminId) throws SQLException {
        return queryOne(c, "SELECT user_id FROM admin WHERE id = ?",
                rs -> rs.getLong("user_id"), adminId);
    }

    @Override
    public Optional<DataCivitas> findCivitas(Connection c, String nimNip) throws SQLException {
        return queryOne(c, """
                SELECT nim_nip, nama, jenis_kelamin, tanggal_lahir, status_civitas,
                       unit, angkatan, status_keanggotaan
                  FROM data_civitas WHERE nim_nip = ?
                """, rs -> new DataCivitas(
                rs.getString("nim_nip"),
                rs.getString("nama"),
                rs.getString("jenis_kelamin").charAt(0),
                localDate(rs, "tanggal_lahir"),
                rs.getString("status_civitas"),
                str(rs, "unit"),
                intObj(rs, "angkatan"),
                rs.getString("status_keanggotaan")), nimNip);
    }

    @Override
    public void insertAdmin(Connection c, Admin a, String username, String passwordHash)
            throws SQLException {
        long userId = insertUser(c, username, passwordHash, a.getEmail(), "admin");
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO admin (user_id, nama, nim_nip, is_super, no_hp)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """)) {
            bind(ps, userId, a.getNama(), a.getNimNip(), a.isSuperAdmin(), a.getNoHp());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    a.setId(rs.getLong(1));
                }
            }
        }
        a.setUserId(userId);
    }

    @Override
    public void updateAdmin(Connection c, Admin a, String username, String passwordHash)
            throws SQLException {
        long userId = findUserIdAdmin(c, a.getId())
                .orElseThrow(() -> new SQLException("Akun admin tidak ditemukan.", "P0002"));
        updateAkun(c, userId, username, passwordHash, a.getEmail());
        execute(c, "UPDATE admin SET no_hp = ?, is_super = ? WHERE id = ?",
                a.getNoHp(), a.isSuperAdmin(), a.getId());
    }

    @Override
    public boolean isSuperAdmin(Connection c, long adminId) throws SQLException {
        return queryOne(c, "SELECT is_super FROM admin WHERE id = ?",
                rs -> rs.getBoolean(1), adminId).orElse(false);
    }

    @Override
    public int countSuperAdminAktif(Connection c) throws SQLException {
        return queryOne(c, """
                SELECT COUNT(*)::int AS jumlah
                  FROM admin a
                  JOIN users u ON u.id = a.user_id
                 WHERE a.is_super = TRUE AND u.is_active = TRUE
                """, rs -> rs.getInt("jumlah")).orElse(0);
    }

    @Override
    public Optional<Long> setActive(Connection c, String entity, long id, boolean active)
            throws SQLException {
        String sql = switch (entity) {
            case "pasien" -> "UPDATE pasien SET is_active = ? WHERE id = ? RETURNING user_id";
            case "dokter" -> "UPDATE dokter SET is_active = ? WHERE id = ? RETURNING user_id";
            case "admin" -> "UPDATE admin SET is_active = ? WHERE id = ? RETURNING user_id";
            default -> throw new SQLException("Jenis data tidak dikenal: " + entity, "22023");
        };
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, active, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.ofNullable(longObj(rs, "user_id")) : Optional.empty();
            }
        }
    }

    // --------------------------------------------------------------- helper

    @Override
    public void setUserActive(Connection c, long userId, boolean active) throws SQLException {
        execute(c, "UPDATE users SET is_active = ? WHERE id = ?", active, userId);
    }

    private long insertUser(Connection c, String username, String passwordHash, String email,
                            String role) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO users (username, password_hash, email, role, is_active, must_change_password)
                VALUES (?, ?, ?, ?, TRUE, FALSE)
                RETURNING id
                """)) {
            bind(ps, username, passwordHash, email, role);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        throw new SQLException("Gagal membuat akun pengguna.", "P0002");
    }

    /**
     * Email kosong saat edit berarti "jangan ubah". Bila email benar-benar berganti,
     * status verifikasi lama dihapus agar tautan verifikasi sebelumnya tidak berlaku.
     */
    private void updateAkun(Connection c, long userId, String username, String passwordHash,
                            String email) throws SQLException {
        String emailLama = queryOne(c,
                "SELECT COALESCE(email, '') AS email FROM users WHERE id = ? FOR UPDATE",
                rs -> rs.getString("email"), userId)
                .orElseThrow(() -> new SQLException("Akun pengguna tidak ditemukan.", "P0002"));

        boolean gantiEmail = email != null && !email.equalsIgnoreCase(emailLama);
        StringBuilder sql = new StringBuilder("UPDATE users SET username = ?");
        List<Object> params = new java.util.ArrayList<>();
        params.add(username);

        if (passwordHash != null) {
            sql.append(", password_hash = ?");
            params.add(passwordHash);
        }
        if (gantiEmail) {
            sql.append(", email = ?, email_verified_at = NULL");
            params.add(email);
        }
        sql.append(" WHERE id = ?");
        params.add(userId);

        execute(c, sql.toString(), params.toArray());
    }
}
