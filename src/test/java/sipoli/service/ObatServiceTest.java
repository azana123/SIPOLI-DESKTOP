package sipoli.service;

import org.junit.jupiter.api.Test;
import sipoli.dao.ObatDao;
import sipoli.model.Actor;
import sipoli.model.Obat;
import sipoli.testutil.FakeTx;
import sipoli.util.DbException;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObatServiceTest {
    @Test
    void tambahStokValidDanMencatatAudit() throws DbException {
        FakeObatDao dao = new FakeObatDao();
        FakeTx tx = new FakeTx();
        ObatService service = new ObatService(dao, tx);

        service.tambahStok(5L, 12, new Actor(3L, 30L), "penerimaan");

        assertEquals(List.of("tambah:5:12:30:penerimaan"), dao.panggilan);
        assertEquals(List.of(3L), tx.auditIds);
    }

    @Test
    void jumlahNolDitolakSebelumDaoDipanggil() {
        ObatService service = new ObatService(new FakeObatDao(), new FakeTx());

        DbException error = assertThrows(DbException.class,
                () -> service.tambahStok(5L, 0, new Actor(3L, 30L), ""));
        assertTrue(error.getMessage().contains("lebih dari 0"));
    }

    @Test
   void kurangStokMengirimDeltaNegatifKeDao() throws DbException {
        FakeObatDao dao = new FakeObatDao();
        ObatService service = new ObatService(dao, new FakeTx());

        service.kurangStok(7L, 2, new Actor(4L, 40L), "resep");

        assertEquals(List.of("kurang:7:2:40:resep"), dao.panggilan);
    }

    private static final class FakeObatDao implements ObatDao {
        final List<String> panggilan = new ArrayList<>();

        @Override public List<Obat> findAll(Connection c) { return List.of(); }
        @Override public Optional<Obat> findById(Connection c, Long id) { return Optional.empty(); }
        @Override public void insert(Connection c, Obat e) { }
        @Override public void update(Connection c, Obat e) { }
        @Override public void delete(Connection c, Long id) { }
        @Override public List<Obat> perluPerhatian(Connection c) { return List.of(); }
        @Override public void create(Connection c, Obat o, long adminId, int stokAwal) {
            panggilan.add("create:" + o.getKodeObat() + ":" + stokAwal);
        }
        @Override public void tambahStok(Connection c, long id, int jumlah, long adminId, String ket) {
            panggilan.add("tambah:" + id + ":" + jumlah + ":" + adminId + ":" + ket);
        }
        @Override public void kurangStok(Connection c, long id, int jumlah, long adminId, String ket) {
            panggilan.add("kurang:" + id + ":" + jumlah + ":" + adminId + ":" + ket);
        }
        @Override public void toggleActive(Connection c, long id, boolean active) {
            panggilan.add("toggle:" + id + ":" + active);
        }
    }
}
