package sipoli.service;

import org.junit.jupiter.api.Test;
import sipoli.dao.ReservasiDao;
import sipoli.model.Actor;
import sipoli.testutil.FakeTx;
import sipoli.util.DbException;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReservasiServiceTest {
    @Test
    void aksiAdminMencatatAuditUserId() throws DbException {
        FakeReservasiDao dao = new FakeReservasiDao();
        FakeTx tx = new FakeTx();
        ReservasiService service = new ReservasiService(dao, tx);

        Actor actor = new Actor(9L, 77L);
        service.checkin(11L, actor);
        service.reschedule(11L, 22L, actor);
        service.batal(12L, "admin", actor);
        service.batalWalkin(31L, actor);

        assertEquals(List.of("checkin:11:77", "reschedule:11:22", "batal:12:admin", "batalWalkin:31"),
                dao.panggilan);
        assertEquals(List.of(9L, 9L, 9L, 9L), tx.auditIds);
    }

    private static final class FakeReservasiDao implements ReservasiDao {
        final List<String> panggilan = new ArrayList<>();

        @Override
        public void checkin(Connection c, long reservasiId, long adminId) {
            panggilan.add("checkin:" + reservasiId + ":" + adminId);
        }

        @Override
        public void reschedule(Connection c, long reservasiId, long jadwalBaruId) {
            panggilan.add("reschedule:" + reservasiId + ":" + jadwalBaruId);
        }

        @Override
        public void batal(Connection c, long reservasiId, String alasan) {
            panggilan.add("batal:" + reservasiId + ":" + alasan);
        }

        @Override
        public void batalWalkin(Connection c, long antreanId) {
            panggilan.add("batalWalkin:" + antreanId);
        }
    }
}
