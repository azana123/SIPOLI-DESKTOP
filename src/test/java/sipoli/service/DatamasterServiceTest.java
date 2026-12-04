package sipoli.service;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import sipoli.dao.DatamasterDao;
import sipoli.model.Actor;
import sipoli.model.Admin;
import sipoli.model.AdminView;
import sipoli.model.DataCivitas;
import sipoli.model.Dokter;
import sipoli.model.DokterView;
import sipoli.model.Pasien;
import sipoli.model.Poli;
import sipoli.testutil.FakeTx;
import sipoli.util.DbException;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatamasterServiceTest {
    @Test
    void pasienBaruWajibPunyaNimNip() {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        DatamasterService service = new DatamasterService(dao, new FakeTx());

        DbException error = assertThrows(DbException.class,
                () -> service.simpanPasien(new Pasien(), new Actor(3L, 30L)));

        assertTrue(error.getMessage().contains("NIM"));
        assertTrue(dao.panggilan.isEmpty());
    }

    @Test
    void pasienBaruMemakaiAuditDanGoldarTidakDikenalJadiNull() throws DbException {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        FakeTx tx = new FakeTx();
        DatamasterService service = new DatamasterService(dao, tx);

        Pasien p = new Pasien();
        p.setNimNip(" 12345678 ");
        p.setGolonganDarah("xyz");
        p.setNoHp("  ");
        service.simpanPasien(p, new Actor(3L, 30L));

        assertEquals("12345678", p.getNimNip());
        assertNull(p.getGolonganDarah());
        assertNull(p.getNoHp());
        assertEquals(List.of(3L), tx.auditIds);
        assertEquals("insertPasien", dao.panggilan.get(0));
    }

    @Test
    void dokterBaruPasswordPendekDitolak() {
        DatamasterService service = new DatamasterService(new FakeDatamasterDao(), new FakeTx());
        Dokter d = dokter("dokter umum", 1);

        DbException error = assertThrows(DbException.class,
                () -> service.simpanDokter(d, "dokter1", "pendek", new Actor(1L, 10L)));

        assertTrue(error.getMessage().contains("8 karakter"));
    }

    @Test
    void dokterBaruMenyimpanHashBcrypt() throws DbException {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        FakeTx tx = new FakeTx();
        DatamasterService service = new DatamasterService(dao, tx);

        service.simpanDokter(dokter("dokter umum", 1), "dokter1", "rahasia123", new Actor(3L, 30L));

        assertTrue(BCrypt.checkpw("rahasia123", dao.hashDokter));
        assertEquals("dokter1", dao.usernameDokter);
        assertEquals("dokter.contoh@polinema.ac.id", dao.emailDokter);
        assertEquals(List.of(3L), tx.auditIds);
    }

    @Test
    void dokterBaruWajibEmail() {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        DatamasterService service = new DatamasterService(dao, new FakeTx());
        Dokter d = dokter("dokter umum", 1);
        d.setEmail("  ");

        DbException error = assertThrows(DbException.class,
                () -> service.simpanDokter(d, "dokter1", "rahasia123", new Actor(3L, 30L)));

        assertTrue(error.getMessage().contains("Email wajib"));
        assertTrue(dao.panggilan.isEmpty());
    }

    @Test
    void emailTidakValidDitolak() {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        DatamasterService service = new DatamasterService(dao, new FakeTx());
        Dokter d = dokter("dokter umum", 1);
        d.setEmail("bukan-email");

        DbException error = assertThrows(DbException.class,
                () -> service.simpanDokter(d, "dokter1", "rahasia123", new Actor(3L, 30L)));

        assertTrue(error.getMessage().contains("Format email"));
    }

    @Test
    void emailDinormalisasiLowercaseDanTrim() throws DbException {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        DatamasterService service = new DatamasterService(dao, new FakeTx());
        Dokter d = dokter("dokter umum", 1);
        d.setEmail("  Budi.Santoso@Polinema.AC.ID  ");

        service.simpanDokter(d, "dokter1", "rahasia123", new Actor(3L, 30L));

        assertEquals("budi.santoso@polinema.ac.id", d.getEmail());
        assertEquals("budi.santoso@polinema.ac.id", dao.emailDokter);
    }

    @Test
    void emailKosongSaatEditBerartiTidakDiubah() throws DbException {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        DatamasterService service = new DatamasterService(dao, new FakeTx());
        Dokter d = dokter("dokter umum", 1);
        d.setId(5L);
        d.setEmail("   ");

        service.simpanDokter(d, "dokter1", "", new Actor(3L, 30L));

        assertNull(d.getEmail());
        assertEquals("updateDokter", dao.panggilan.get(0));
    }

    @Test
    void poliDitolakBilaBukanSuperAdmin() {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        DatamasterService service = new DatamasterService(dao, new FakeTx());
        Poli poli = new Poli();
        poli.setNama("Umum");

        DbException error = assertThrows(DbException.class,
                () -> service.simpanPoli(poli, new Actor(3L, 30L)));

        assertTrue(error.getMessage().contains("Super Admin"));
        assertEquals(0, dao.jumlahInsertPoli);
    }

    @Test
    void adminBaruMemakaiNamaDariCivitas() throws DbException {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        dao.superAdmin = true;
        dao.civitas = new DataCivitas("12345678", "Budi Santoso", 'L',
                LocalDate.of(2000, 1, 1), "mahasiswa", "Informatika", 2020, "aktif");
        DatamasterService service = new DatamasterService(dao, new FakeTx());

        Admin admin = new Admin();
        admin.setNimNip("12345678");
        admin.setEmail("Budi@Polinema.ac.id");
        service.simpanAdmin(admin, "budi", "rahasia123", new Actor(3L, 30L));

        assertEquals("Budi Santoso", admin.getNama());
        assertEquals("budi@polinema.ac.id", admin.getEmail());
        assertEquals("adminBaru:Budi Santoso", dao.panggilan.get(0));
        assertEquals("budi@polinema.ac.id", dao.emailAdmin);
        assertTrue(BCrypt.checkpw("rahasia123", dao.hashAdmin));
    }

    @Test
    void adminBaruDitolakBilaCivitasTidakAktif() {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        dao.superAdmin = true;
        dao.civitas = new DataCivitas("12345678", "Budi", 'L',
                LocalDate.of(2000, 1, 1), "mahasiswa", "Informatika", 2020, "cuti");
        DatamasterService service = new DatamasterService(dao, new FakeTx());
        Admin admin = new Admin();
        admin.setNimNip("12345678");
        admin.setEmail("budi@polinema.ac.id");

        DbException error = assertThrows(DbException.class,
                () -> service.simpanAdmin(admin, "budi", "rahasia123", new Actor(3L, 30L)));

        assertTrue(error.getMessage().contains("tidak aktif"));
    }

    @Test
    void superAdminTerakhirTidakBolehDinonaktifkan() {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        dao.superAdmin = true;
        dao.targetSuper = true;
        dao.jumlahSuper = 1;
        DatamasterService service = new DatamasterService(dao, new FakeTx());

        DbException error = assertThrows(DbException.class,
                () -> service.toggleActive("admin", 30L, false, new Actor(3L, 30L)));

        assertTrue(error.getMessage().contains("terakhir"));
    }

    @Test
    void menonaktifkanProfilIkutMenonaktifkanAkun() throws DbException {
        FakeDatamasterDao dao = new FakeDatamasterDao();
        DatamasterService service = new DatamasterService(dao, new FakeTx());

        service.toggleActive("dokter", 5L, false, new Actor(3L, 30L));

        assertEquals("setActive:dokter:5:false", dao.panggilan.get(0));
        assertEquals("userActive:99:false", dao.panggilan.get(1));
    }

    private static Dokter dokter(String profesi, int poliId) {
        Dokter d = new Dokter();
        d.setNama("dr. Contoh");
        d.setProfesi(profesi);
        d.setPoliId(poliId);
        d.setEmail("dokter.contoh@polinema.ac.id");
        return d;
    }

    private static final class FakeDatamasterDao implements DatamasterDao {
        final List<String> panggilan = new ArrayList<>();
        boolean superAdmin;
        boolean targetSuper;
        int jumlahSuper = 1;
        DataCivitas civitas;
        String hashDokter;
        String usernameDokter;
        String emailDokter;
        String hashAdmin;
        String emailAdmin;
        int jumlahInsertPoli;

        @Override public List<Pasien> findPasien(Connection c) { return List.of(); }
        @Override public void insertPasien(Connection c, Pasien p) { panggilan.add("insertPasien"); }
        @Override public void updatePasien(Connection c, Pasien p) { panggilan.add("updatePasien"); }
        @Override public List<DokterView> findDokter(Connection c) { return List.of(); }
        @Override public Optional<Long> findUserIdDokter(Connection c, long id) { return Optional.of(99L); }

        @Override public void insertDokter(Connection c, Dokter d, String username, String hash) {
            usernameDokter = username;
            emailDokter = d.getEmail();
            hashDokter = hash;
            d.setId(5L);
            panggilan.add("insertDokter");
        }

        @Override public void updateDokter(Connection c, Dokter d, String username, String hash) {
            panggilan.add("updateDokter");
        }
        @Override public List<Poli> findPoli(Connection c) { return List.of(); }

        @Override public void insertPoli(Connection c, Poli p) {
            jumlahInsertPoli++;
            panggilan.add("insertPoli");
        }

        @Override public void updatePoli(Connection c, Poli p) { }
        @Override public List<AdminView> findAdmin(Connection c) { return List.of(); }
        @Override public Optional<Long> findUserIdAdmin(Connection c, long id) { return Optional.of(99L); }

        @Override public Optional<DataCivitas> findCivitas(Connection c, String nimNip) {
            return Optional.ofNullable(civitas);
        }

        @Override public void insertAdmin(Connection c, Admin a, String username, String hash) {
            hashAdmin = hash;
            emailAdmin = a.getEmail();
            a.setId(7L);
            panggilan.add("adminBaru:" + a.getNama());
        }

        @Override public void updateAdmin(Connection c, Admin a, String username, String hash) { }
        @Override public boolean isSuperAdmin(Connection c, long adminId) { return superAdmin; }
        @Override public int countSuperAdminAktif(Connection c) { return jumlahSuper; }

        @Override public Optional<Long> setActive(Connection c, String entity, long id, boolean active) {
            panggilan.add("setActive:" + entity + ":" + id + ":" + active);
            return Optional.of(99L);
        }

        @Override public void setUserActive(Connection c, long userId, boolean active) {
            panggilan.add("userActive:" + userId + ":" + active);
        }
    }
}
