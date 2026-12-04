package sipoli.service;

import org.junit.jupiter.api.Test;
import sipoli.dao.ResepDao;
import sipoli.model.Actor;
import sipoli.model.HasilPenyerahan;
import sipoli.model.PengaturanKlinik;
import sipoli.model.ResepDetailView;
import sipoli.model.ResepView;
import sipoli.testutil.FakeTx;
import sipoli.util.DbException;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResepServiceTest {
    @Test
    void statusDiserahkanHarusLewatProsesPenyerahan() {
        FakeResepDao dao = new FakeResepDao();
        ResepService service = new ResepService(dao, new FakeTx());

        DbException error = assertThrows(DbException.class,
                () -> service.ubahStatus(5L, "diserahkan", "sudah diambil", new Actor(9L, 77L)));

        assertTrue(error.getMessage().contains("proses penyerahan"));
        assertTrue(dao.panggilan.isEmpty());
    }

    @Test
    void statusDisiapkanDiteruskanDenganPemisahanActor() throws DbException {
        FakeResepDao dao = new FakeResepDao();
        FakeTx tx = new FakeTx();
        ResepService service = new ResepService(dao, tx);

        service.ubahStatus(5L, "disiapkan", null, new Actor(9L, 77L));

        assertEquals(List.of("update:5:disiapkan:null:77"), dao.panggilan);
        assertEquals(List.of(9L), tx.auditIds);
    }

    @Test
    void statusTidakValidDitolakSebelumDaoDipanggil() {
        FakeResepDao dao = new FakeResepDao();
        ResepService service = new ResepService(dao, new FakeTx());

        DbException error = assertThrows(DbException.class,
                () -> service.ubahStatus(5L, "menunggu", null, new Actor(9L, 77L)));

        assertTrue(error.getMessage().contains("Status"));
        assertTrue(dao.panggilan.isEmpty());
    }

    @Test
    void prosesPenyerahanMengirimItemTerpilihDanAdminId() throws DbException {
        FakeResepDao dao = new FakeResepDao();
        FakeTx tx = new FakeTx();
        ResepService service = new ResepService(dao, tx);

        HasilPenyerahan hasil = service.prosesPenyerahan(5L, Set.of(4L, 3L),
                "sudah lengkap", new Actor(9L, 77L));

        assertEquals(List.of("serah:5:[3, 4]:sudah lengkap:77"), dao.panggilan);
        assertEquals(List.of(9L), tx.auditIds);
        assertEquals(1, hasil.jumlahDiserahkan());
        assertEquals(2, hasil.jumlahPerluLuar());
    }

    @Test
    void catatCetakMencatatAdminTanpaMengubahStok() throws DbException {
        FakeResepDao dao = new FakeResepDao();
        FakeTx tx = new FakeTx();
        ResepService service = new ResepService(dao, tx);

        service.catatCetak(5L, new Actor(9L, 77L));

        assertEquals(List.of("cetak:5:77"), dao.panggilan);
        assertEquals(List.of(9L), tx.auditIds);
    }

    @Test
    void detailTidakDitemukanDitolak() {
        FakeResepDao dao = new FakeResepDao();
        dao.detail = Optional.empty();
        ResepService service = new ResepService(dao, new FakeTx());

        DbException error = assertThrows(DbException.class, () -> service.detail(8L));

        assertTrue(error.getMessage().contains("tidak ditemukan"));
    }

    private static final class FakeResepDao implements ResepDao {
        final List<String> panggilan = new ArrayList<>();
        Optional<ResepDetailView> detail = Optional.empty();

        @Override
        public List<ResepView> daftar(Connection connection) {
            return List.of();
        }

        @Override
        public Optional<ResepDetailView> detail(Connection connection, long permintaanId) {
            return detail;
        }

        @Override
        public void updateStatus(Connection connection, long permintaanId, String statusBaru,
                                 String catatan, long adminId) {
            panggilan.add("update:" + permintaanId + ":" + statusBaru + ":" + catatan + ":" + adminId);
        }

        @Override
        public HasilPenyerahan prosesPenyerahan(Connection connection, long permintaanId,
                                                Set<Long> serahkanIds, String catatan, long adminId) {
            panggilan.add("serah:" + permintaanId + ":"
                    + serahkanIds.stream().sorted().toList() + ":" + catatan + ":" + adminId);
            return new HasilPenyerahan(1, 2);
        }

        @Override
        public void catatCetak(Connection connection, long permintaanId, long adminId) {
            panggilan.add("cetak:" + permintaanId + ":" + adminId);
        }

        @Override
        public PengaturanKlinik pengaturanKlinik(Connection connection) {
            return new PengaturanKlinik("Klinik", "", "", "", "", "");
        }
    }
}
