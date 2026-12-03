package sipoli.service;

import org.mindrot.jbcrypt.BCrypt;
import sipoli.dao.AuthDao;
import sipoli.dao.JdbcAuthDao;
import sipoli.model.User;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

import java.time.Instant;
import java.util.Set;

/** Login: bcrypt + lockout 5x/15 menit + ambil profil_id. Mirror process-login.php. */
public class AuthService {
    private static final String PESAN_GAGAL =
            "Username atau password salah, atau akun sedang tidak dapat digunakan.";
    private static final String HASH_DUMMY =
            "$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi";
    private static final Set<String> TABEL_PROFIL = Set.of("admin", "dokter", "pasien");

    private final AuthDao dao;
    private final TransactionRunner tx;

    public AuthService() {
        this(new JdbcAuthDao(), TransactionRunner.jdbc());
    }

    /** Constructor untuk tes: DAO dan transaksi bisa di-fake. */
    public AuthService(AuthDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    private record HasilLogin(User user, Long userIdGagal) { }

    public User login(String username, String password) throws DbException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new DbException("Semua field harus diisi.");
        }

        HasilLogin hasil = tx.run(connection -> {
            User user = dao.findByUsername(connection, username.trim()).orElse(null);
            boolean passwordBenar = BCrypt.checkpw(
                    password, user != null ? user.getPasswordHash() : HASH_DUMMY);

            if (user == null || !user.isActive() || sedangTerkunci(user)) {
                return new HasilLogin(null, null);
            }
            if (!passwordBenar) {
                // Jangan panggil fn_login_gagal() di transaksi ini: exception akan di-rollback.
                return new HasilLogin(null, user.getId());
            }
            // Aplikasi desktop ini khusus admin. Akun dokter/pasien tidak diberi akses.
            if (!"admin".equals(user.getRole())) {
                return new HasilLogin(null, null);
            }

            String tabel = TABEL_PROFIL.contains(user.getRole()) ? user.getRole() : null;
            if (tabel == null) {
                throw new DbException("Role pengguna tidak valid.");
            }
            long profilId = dao.findProfileId(connection, user.getId(), tabel)
                    .orElseThrow(() -> new DbException("Profil akun belum lengkap. Hubungi admin."));

            dao.loginBerhasil(connection, user.getId());
            user.setProfileId(profilId);
            user.setFailedLoginCount(0);
            user.setLockedUntil(null);
            user.setLastLoginAt(Instant.now());
            return new HasilLogin(user, null);
        });

        if (hasil.userIdGagal() != null) {
            long userId = hasil.userIdGagal();
            tx.run(connection -> {
                dao.loginGagal(connection, userId);
                return null;
            });
        }
        if (hasil.user() == null) {
            throw new DbException(PESAN_GAGAL);
        }
        return hasil.user();
    }

    /** Dipanggil setelah login bila must_change_password = true, atau dari pengaturan akun. */
    public void changePassword(long userId, String passwordBaru) throws DbException {
        if (passwordBaru == null || passwordBaru.length() < 8) {
            throw new DbException("Kata sandi baru minimal 8 karakter.");
        }
        String hash = BCrypt.hashpw(passwordBaru, BCrypt.gensalt());
        tx.run(userId, connection -> {
            dao.updatePassword(connection, userId, hash);
            return null;
        });
    }

    private boolean sedangTerkunci(User user) {
        return user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now());
    }
}
