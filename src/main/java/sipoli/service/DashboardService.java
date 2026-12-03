package sipoli.service;

import sipoli.dao.DashboardDao;
import sipoli.dao.JdbcDashboardDao;
import sipoli.model.DashboardSummary;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

/** Menyajikan ringkasan dashboard admin. */
public class DashboardService {
    private final DashboardDao dao;
    private final TransactionRunner tx;

    public DashboardService() {
        this(new JdbcDashboardDao(), TransactionRunner.jdbc());
    }

    public DashboardService(DashboardDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    public DashboardSummary muat() throws DbException {
        return tx.run(dao::summary);
    }
}
