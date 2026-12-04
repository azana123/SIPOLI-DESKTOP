package sipoli.service;

import org.junit.jupiter.api.Test;
import sipoli.dao.DashboardDao;
import sipoli.model.DashboardSummary;
import sipoli.model.KuotaPoli;
import sipoli.model.ReservasiView;
import sipoli.testutil.FakeTx;
import sipoli.util.DbException;

import java.sql.Connection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class DashboardServiceTest {
    @Test
    void ringkasanDiteruskanDariDao() throws DbException {
        DashboardSummary ringkasan = new DashboardSummary(4, 2, 1, 3, List.of(), List.of());
        DashboardService service = new DashboardService(new FakeDashboardDao(ringkasan), new FakeTx());

        assertSame(ringkasan, service.muat());
        assertEquals(4, ringkasan.reservasiHariIni());
    }

    private static final class FakeDashboardDao implements DashboardDao {
        private final DashboardSummary ringkasan;

        private FakeDashboardDao(DashboardSummary ringkasan) {
            this.ringkasan = ringkasan;
        }

        @Override
        public DashboardSummary summary(Connection connection) {
            return ringkasan;
        }

        @Override
        public List<KuotaPoli> kuotaPerPoli(Connection connection) {
            return List.of();
        }

        @Override
        public List<ReservasiView> reservasiHariIni(Connection connection) {
            return List.of();
        }
    }
}
