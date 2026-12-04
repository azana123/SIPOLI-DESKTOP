package sipoli.service;

import org.junit.jupiter.api.Test;
import sipoli.dao.JadwalDao;
import sipoli.model.Actor;
import sipoli.model.Jadwal;
import sipoli.model.JadwalView;
import sipoli.testutil.FakeTx;
import sipoli.util.DbException;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JadwalServiceTest {
    @Test
    void jadwalLewatDitolakSebelumInsert() {
        FakeJadwalDao dao = new FakeJadwalDao();
        dao.statusEfektif = "selesai";
        JadwalService service = new JadwalService(dao, new FakeTx());

        DbException error = assertThrows(DbException.class,
                () -> service.tambah(jadwal(), new Actor(9L, 77L)));

        assertTrue(error.getMessage().contains("sudah lewat"));
        assertEquals(0, dao.jumlahInsert);
    }

    @Test
    void jadwalAktifDisimpanDenganAuditUserId() throws DbException {
        FakeJadwalDao dao = new FakeJadwalDao();
        FakeTx tx = new FakeTx();
        JadwalService service = new JadwalService(dao, tx);

        service.tambah(jadwal(), new Actor(9L, 77L));

        assertEquals(1, dao.jumlahInsert);
        assertEquals(List.of(9L), tx.auditIds);
    }

    @Test
    void tutupJadwalSelesaiDitolakSebelumDaoTutup() {
        FakeJadwalDao dao = new FakeJadwalDao();
        dao.statusEfektif = "selesai";
        dao.tersimpan = jadwal();
        dao.tersimpan.setId(15L);
        JadwalService service = new JadwalService(dao, new FakeTx());

        DbException error = assertThrows(DbException.class,
                () -> service.tutup(15L, new Actor(9L, 77L)));

        assertTrue(error.getMessage().contains("sudah selesai"));
        assertEquals(0, dao.jumlahTutup);
    }

    private static Jadwal jadwal() {
        Jadwal j = new Jadwal();
        j.setPoliId(1);
        j.setTanggal(LocalDate.of(2026, 12, 10));
        j.setJamMulai(LocalTime.of(8, 0));
        j.setJamSelesai(LocalTime.of(12, 0));
        j.setStatus("buka");
        return j;
    }

    private static final class FakeJadwalDao implements JadwalDao {
        String statusEfektif = "buka";
        int jumlahInsert;
        int jumlahTutup;
        Jadwal tersimpan;

        @Override
        public List<Jadwal> findAll(Connection connection) {
            return List.of();
        }

        @Override
        public Optional<Jadwal> findById(Connection connection, Long id) {
            return Optional.ofNullable(tersimpan);
        }

        @Override
        public void insert(Connection connection, Jadwal entity) {
            jumlahInsert++;
        }

        @Override
        public void update(Connection connection, Jadwal entity) { }

        @Override
        public void delete(Connection connection, Long id) { }

        @Override
        public List<JadwalView> findView(Connection connection) {
            return List.of();
        }

        @Override
        public void tutup(Connection connection, long id) {
            jumlahTutup++;
        }

        @Override
        public String statusEfektif(Connection connection, String status, LocalDate tanggal,
                                    LocalTime jamSelesai) {
            return statusEfektif;
        }
    }
}
