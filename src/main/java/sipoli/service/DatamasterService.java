package sipoli.service;

import org.mindrot.jbcrypt.BCrypt;
import sipoli.dao.DatamasterDao;
import sipoli.dao.JdbcDatamasterDao;
import sipoli.model.Actor;
import sipoli.model.Admin;
import sipoli.model.AdminView;
import sipoli.model.DataCivitas;
import sipoli.model.Dokter;
import sipoli.model.DokterView;
import sipoli.model.Pasien;
import sipoli.model.Poli;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Aturan data master, mengikuti {@code services/DatamasterService.php}.
 *
 * <p>Pasien baru hanya membutuhkan NIM/NIP; data diri diisi trigger civitas.
 * Pembuatan akun dokter/admin memakai bcrypt dan satu transaksi bersama profil.
 * Operasi poli/admin dibatasi Super Admin.</p>
 */
public class DatamasterService {
    private static final Set<String> GOLDAR = Set.of(
            "A", "B", "AB", "O", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
    private static final Set<String> PROFESI = Set.of("dokter umum", "dokter gigi", "psikolog");
    private static final Set<String> ENTITAS = Set.of("pasien", "dokter", "admin");
    private static final Pattern POLA_EMAIL = Pattern.compile(
            "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*"
                    + "@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,63}$");

    private final DatamasterDao dao;
    private final TransactionRunner tx;

    public DatamasterService() {
        this(new JdbcDatamasterDao(), TransactionRunner.jdbc());
    }

    public DatamasterService(DatamasterDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    // ------------------------------------------------------------------ baca

    public List<Pasien> daftarPasien() throws DbException {
        return tx.run(dao::findPasien);
    }

    public List<DokterView> daftarDokter() throws DbException {
        return tx.run(dao::findDokter);
    }

    public List<DokterView> daftarDokterAktif() throws DbException {
        return daftarDokter().stream().filter(DokterView::active).toList();
    }

    public List<Poli> daftarPoli() throws DbException {
        return tx.run(dao::findPoli);
    }

    public List<AdminView> daftarAdmin() throws DbException {
        return tx.run(dao::findAdmin);
    }

    public DataCivitas cariCivitas(String nimNip) throws DbException {
        if (nimNip == null || nimNip.isBlank()) {
            throw new DbException("NIM/NIP wajib diisi.");
        }
        return tx.run(c -> dao.findCivitas(c, nimNip.trim())
                .orElseThrow(() -> new DbException(
                        "NIM/NIP " + nimNip.trim() + " tidak ditemukan pada data civitas.")));
    }

    public boolean isSuperAdmin(Actor actor) throws DbException {
        if (actor == null || actor.adminId() <= 0) {
            return false;
        }
        return tx.run(c -> dao.isSuperAdmin(c, actor.adminId()));
    }

    // ---------------------------------------------------------------- pasien

    /** Pasien baru: NIM/NIP + data opsional. Pasien lama: hanya HP/golongan/alergi. */
    public Pasien simpanPasien(Pasien pasien, Actor actor) throws DbException {
        pasien.setNoHp(kosongJadiNull(pasien.getNoHp()));
        pasien.setRiwayatAlergi(kosongJadiNull(pasien.getRiwayatAlergi()));
        pasien.setGolonganDarah(normalisasiGoldar(pasien.getGolonganDarah()));

        if (pasien.getId() > 0) {
            return tx.run(actor.userId(), c -> {
                dao.updatePasien(c, pasien);
                return pasien;
            });
        }

        String nimNip = teks(pasien.getNimNip());
        if (nimNip.isEmpty()) {
            throw new DbException("NIM atau NIP wajib diisi.");
        }
        pasien.setNimNip(nimNip);

        return tx.run(actor.userId(), c -> {
            dao.insertPasien(c, pasien);
            return pasien;
        });
    }

    // ---------------------------------------------------------------- dokter

    public Dokter simpanDokter(Dokter dokter, String username, String password, Actor actor)
            throws DbException {
        String nama = teks(dokter.getNama());
        String user = teks(username);
        String profesi = teks(dokter.getProfesi()).toLowerCase(Locale.ROOT);
        String email = emailBaru(dokter.getEmail(), dokter.getId() <= 0);
        String sandi = password == null ? "" : password;

        if (nama.isEmpty() || user.isEmpty() || dokter.getPoliId() <= 0) {
            throw new DbException("Nama, username, dan poli layanan wajib diisi.");
        }
        if (!PROFESI.contains(profesi)) {
            throw new DbException("Pilihan profesi tidak sesuai.");
        }
        if (dokter.getId() <= 0 && sandi.length() < 8) {
            throw new DbException("Kata sandi akun baru minimal 8 karakter.");
        }
        if (dokter.getId() > 0 && !sandi.isEmpty() && sandi.length() < 8) {
            throw new DbException("Kata sandi baru minimal 8 karakter.");
        }

        dokter.setNama(nama);
        dokter.setProfesi(profesi);
        dokter.setEmail(email);
        dokter.setNoStr(kosongJadiNull(dokter.getNoStr()));
        dokter.setNoHp(kosongJadiNull(dokter.getNoHp()));
        String hash = sandi.isEmpty() ? null : BCrypt.hashpw(sandi, BCrypt.gensalt());

        return tx.run(actor.userId(), c -> {
            if (dokter.getId() > 0) {
                dao.updateDokter(c, dokter, user, hash);
            } else {
                dao.insertDokter(c, dokter, user, hash);
            }
            return dokter;
        });
    }

    // ------------------------------------------------------------------ poli

    public Poli simpanPoli(Poli poli, Actor actor) throws DbException {
        String nama = teks(poli.getNama());
        if (nama.isEmpty()) {
            throw new DbException("Nama poli wajib diisi.");
        }
        poli.setNama(nama);
        if (poli.isButuhReservasi()) {
            int kuota = poli.getKuotaHarian() == null ? 5 : poli.getKuotaHarian();
            poli.setKuotaHarian(Math.max(1, kuota));
        } else {
            poli.setKuotaHarian(null);
        }
        if (poli.getDurasiMenit() != null && poli.getDurasiMenit() > 0) {
            poli.setDurasiMenit(Math.max(5, poli.getDurasiMenit()));
        } else {
            poli.setDurasiMenit(null);
        }

        return tx.run(actor.userId(), c -> {
            pastikanSuperAdmin(c, actor);
            if (poli.getId() > 0) {
                dao.updatePoli(c, poli);
            } else {
                dao.insertPoli(c, poli);
            }
            return poli;
        });
    }

    // ----------------------------------------------------------------- admin

    public Admin simpanAdmin(Admin admin, String username, String password, Actor actor)
            throws DbException {
        String user = teks(username);
        String email = emailBaru(admin.getEmail(), admin.getId() <= 0);
        String sandi = password == null ? "" : password;
        if (user.isEmpty()) {
            throw new DbException("Username wajib diisi.");
        }

        admin.setEmail(email);

        if (admin.getId() > 0) {
            if (admin.getId() == actor.adminId() && !admin.isSuperAdmin()) {
                throw new DbException("Anda tidak dapat menurunkan peran Super Admin sendiri.");
            }
            if (!sandi.isEmpty() && sandi.length() < 8) {
                throw new DbException("Kata sandi baru minimal 8 karakter.");
            }
            admin.setNoHp(kosongJadiNull(admin.getNoHp()));
            String hash = sandi.isEmpty() ? null : BCrypt.hashpw(sandi, BCrypt.gensalt());
            return tx.run(actor.userId(), c -> {
                pastikanSuperAdmin(c, actor);
                dao.updateAdmin(c, admin, user, hash);
                return admin;
            });
        }

        String nimNip = teks(admin.getNimNip());
        if (nimNip.isEmpty() || sandi.length() < 8) {
            throw new DbException("NIM/NIP civitas wajib diisi dan kata sandi minimal 8 karakter.");
        }
        admin.setNimNip(nimNip);
        admin.setNoHp(kosongJadiNull(admin.getNoHp()));
        String hash = BCrypt.hashpw(sandi, BCrypt.gensalt());

        return tx.run(actor.userId(), c -> {
            pastikanSuperAdmin(c, actor);
            DataCivitas civitas = dao.findCivitas(c, nimNip)
                    .orElseThrow(() -> new DbException(
                            "NIM/NIP " + nimNip + " tidak ditemukan pada data civitas."));
            if (!"aktif".equals(civitas.statusKeanggotaan())) {
                throw new DbException("Civitas dengan NIM/NIP " + nimNip + " tidak aktif.");
            }
            admin.setNama(civitas.nama());
            dao.insertAdmin(c, admin, user, hash);
            return admin;
        });
    }

    // ---------------------------------------------------------------- status

    public void toggleActive(String entity, long id, boolean active, Actor actor) throws DbException {
        if (!ENTITAS.contains(entity)) {
            throw new DbException("Jenis data tidak dikenal.");
        }
        if (id <= 0) {
            throw new DbException("Data tidak ditemukan.");
        }

        tx.run(actor.userId(), c -> {
            if ("admin".equals(entity)) {
                pastikanSuperAdmin(c, actor);
                if (!active && dao.isSuperAdmin(c, id) && dao.countSuperAdminAktif(c) <= 1) {
                    throw new DbException("Super Admin terakhir tidak dapat dinonaktifkan.");
                }
            }
            var userId = dao.setActive(c, entity, id, active);
            if (userId.isPresent() && userId.get() > 0) {
                dao.setUserActive(c, userId.get(), active);
            }
            return null;
        });
    }

    // --------------------------------------------------------------- helper

    private void pastikanSuperAdmin(Connection c, Actor actor) throws SQLException, DbException {
        if (actor == null || actor.adminId() <= 0 || !dao.isSuperAdmin(c, actor.adminId())) {
            throw new DbException("Hanya Super Admin yang dapat melakukan aksi ini.");
        }
    }

    /**
     * Email disimpan lowercase. Saat edit, string kosong berarti "jangan ubah"
     * sehingga dikembalikan sebagai null, sama seperti form web.
     */
    private static String emailBaru(String email, boolean wajib) throws DbException {
        String nilai = teks(email).toLowerCase(Locale.ROOT);
        if (nilai.isEmpty()) {
            if (wajib) {
                throw new DbException("Email wajib diisi.");
            }
            return null;
        }
        if (nilai.length() > 254 || !POLA_EMAIL.matcher(nilai).matches()) {
            throw new DbException("Format email tidak valid.");
        }
        return nilai;
    }

    private static String normalisasiGoldar(String goldar) {
        String nilai = teks(goldar).toUpperCase(Locale.ROOT);
        return GOLDAR.contains(nilai) ? nilai : null;
    }

    private static String teks(String nilai) {
        return nilai == null ? "" : nilai.trim();
    }

    private static String kosongJadiNull(String nilai) {
        String teks = teks(nilai);
        return teks.isEmpty() ? null : teks;
    }
}
