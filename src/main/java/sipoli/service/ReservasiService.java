package sipoli.service;

import sipoli.dao.JdbcReservasiDao;
import sipoli.dao.ReservasiDao;
import sipoli.model.Actor;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

/** Aksi admin pada reservasi. Aturan status ada di function/trigger PostgreSQL. */
public class ReservasiService {
    private final ReservasiDao dao;
    private final TransactionRunner tx;

    public ReservasiService() {
        this(new JdbcReservasiDao(), TransactionRunner.jdbc());
    }

    public ReservasiService(ReservasiDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    public void checkin(long reservasiId, Actor actor) throws DbException {
        tx.run(actor.userId(), connection -> {
            dao.checkin(connection, reservasiId, actor.adminId());
            return null;
        });
    }

    public void reschedule(long reservasiId, long jadwalBaruId, Actor actor) throws DbException {
        tx.run(actor.userId(), connection -> {
            dao.reschedule(connection, reservasiId, jadwalBaruId);
            return null;
        });
    }

    public void batal(long reservasiId, String alasan, Actor actor) throws DbException {
        tx.run(actor.userId(), connection -> {
            dao.batal(connection, reservasiId, alasan);
            return null;
        });
    }

    public void batalWalkin(long antreanId, Actor actor) throws DbException {
        tx.run(actor.userId(), connection -> {
            dao.batalWalkin(connection, antreanId);
            return null;
        });
    }
}
