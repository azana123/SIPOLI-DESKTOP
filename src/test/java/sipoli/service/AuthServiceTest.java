package sipoli.service;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import sipoli.dao.AuthDao;
import sipoli.model.User;
import sipoli.testutil.FakeTx;
import sipoli.util.DbException;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {
    private static final String HASH = BCrypt.hashpw("rahasia123", BCrypt.gensalt(4));

    private User user(String username, boolean aktif, Instant terkunci) {
        User u = new User();
        u.setId(1L);
        u.setUsername(username);
        u.setPasswordHash(HASH);
        u.setRole("admin");
        u.setActive(aktif);
        u.setLockedUntil(terkunci);
        return u;
    }

    @Test
    void loginBerhasilMengisiProfilId() throws DbException {
        FakeAuthDao dao = new FakeAuthDao(user("admin", true, null));
        FakeTx tx = new FakeTx();
        AuthService service = new AuthService(dao, tx);

        User hasil = service.login("admin", "rahasia123");

        assertEquals(77L, hasil.getProfileId());
        assertNotNull(hasil.getLastLoginAt());
        assertEquals(1, dao.berhasil);
        assertEquals(0, dao.gagal);
        assertEquals(1, tx.jumlahTransaksi);
    }

    @Test
    void passwordSalahMenambahLockoutDiTransaksiTerpisah() {
        FakeAuthDao dao = new FakeAuthDao(user("admin", true, null));
        FakeTx tx = new FakeTx();
        AuthService service = new AuthService(dao, tx);

        DbException error = assertThrows(DbException.class,
                () -> service.login("admin", "salah"));

        assertNotNull(error.getMessage());
        assertEquals(1, dao.gagal);
        assertEquals(0, dao.berhasil);
        assertEquals(2, tx.jumlahTransaksi);
    }

    @Test
    void akunTerkunciTidakMenambahGagal() {
        FakeAuthDao dao = new FakeAuthDao(user("admin", true, Instant.now().plusSeconds(600)));
        AuthService service = new AuthService(dao, new FakeTx());

        assertThrows(DbException.class, () -> service.login("admin", "rahasia123"));
        assertEquals(0, dao.gagal);
    }

    @Test
    void akunNonaktifDitolak() {
        FakeAuthDao dao = new FakeAuthDao(user("admin", false, null));
        AuthService service = new AuthService(dao, new FakeTx());

        assertThrows(DbException.class, () -> service.login("admin", "rahasia123"));
        assertEquals(0, dao.gagal);
    }

    @Test
    void akunNonAdminDitolakTanpaMenambahLockout() {
        User dokter = user("dokter", true, null);
        dokter.setRole("dokter");
        FakeAuthDao dao = new FakeAuthDao(dokter);
        AuthService service = new AuthService(dao, new FakeTx());

        assertThrows(DbException.class, () -> service.login("dokter", "rahasia123"));
        assertEquals(0, dao.gagal);
        assertEquals(0, dao.berhasil);
    }

    @Test
    void gantiPasswordMenyimpanHashBaruDanAudit() throws DbException {
        FakeAuthDao dao = new FakeAuthDao(user("admin", true, null));
        FakeTx tx = new FakeTx();
        AuthService service = new AuthService(dao, tx);

        service.changePassword(1L, "sandiBaru123");

        assertTrue(BCrypt.checkpw("sandiBaru123", dao.hashPasswordBaru));
        assertEquals(List.of(1L), tx.auditIds);
    }

    @Test
    void gantiPasswordTerlaluPendekDitolak() {
        AuthService service = new AuthService(new FakeAuthDao(user("admin", true, null)), new FakeTx());

        assertThrows(DbException.class, () -> service.changePassword(1L, "pendek"));
    }

    private static final class FakeAuthDao implements AuthDao {
        private final Map<String, User> users = new HashMap<>();
        private int gagal;
        private int berhasil;
        private String hashPasswordBaru;

        private FakeAuthDao(User user) {
            users.put(user.getUsername(), user);
        }

        @Override
        public Optional<User> findByUsername(Connection c, String username) {
            return Optional.ofNullable(users.get(username));
        }

        @Override
        public void loginGagal(Connection c, long userId) {
            gagal++;
        }

        @Override
        public void loginBerhasil(Connection c, long userId) {
            berhasil++;
        }

        @Override
        public void updatePassword(Connection c, long userId, String passwordHash) {
            hashPasswordBaru = passwordHash;
        }

        @Override
        public Optional<Long> findProfileId(Connection c, long userId, String tableName)
                throws SQLException {
            return Optional.of(77L);
        }
    }
}
