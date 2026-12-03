package sipoli.dao;

import sipoli.model.DashboardSummary;
import sipoli.model.KuotaPoli;
import sipoli.model.ReservasiView;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Kontrak query baca dashboard admin (mirror QueryAdminDashboard.php). */
public interface DashboardDao {
    DashboardSummary summary(Connection connection) throws SQLException;

    List<KuotaPoli> kuotaPerPoli(Connection connection) throws SQLException;

    List<ReservasiView> reservasiHariIni(Connection connection) throws SQLException;
}
