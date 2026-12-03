package sipoli.service;

import sipoli.dao.JdbcNotifikasiDao;
import sipoli.dao.NotifikasiDao;
import sipoli.model.Actor;
import sipoli.model.NotifikasiView;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

import java.util.List;

/** Notifikasi in-app milik user yang sedang login. */
public class NotifikasiService {
    private final NotifikasiDao dao;
    private final TransactionRunner tx;

    public NotifikasiService() {
        this(new JdbcNotifikasiDao(), TransactionRunner.jdbc());
    }

    public NotifikasiService(NotifikasiDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    public List<NotifikasiView> daftar(Actor actor) throws DbException {
        return tx.run(connection -> dao.daftar(connection, actor.userId()));
    }

    public int bacaSemua(Actor actor) throws DbException {
        return tx.run(actor.userId(), connection -> dao.bacaSemua(connection, actor.userId()));
    }

    public void tandaiDibaca(long inboxId, boolean aksiSelesai, Actor actor) throws DbException {
        tx.run(actor.userId(), connection -> {
            if (!dao.tandaiDibaca(connection, actor.userId(), inboxId, aksiSelesai)) {
                throw new DbException("Notifikasi tidak ditemukan.");
            }
            return null;
        });
    }
}
