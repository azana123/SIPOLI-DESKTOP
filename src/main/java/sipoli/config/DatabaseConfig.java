package sipoli.config;

/**
 * Konfigurasi koneksi PostgreSQL untuk aplikasi desktop.
 *
 * <p>Nama variabel memakai awalan {@code SIPOLI_DB_} supaya tidak bertabrakan
 * dengan konfigurasi aplikasi lain di mesin yang sama.</p>
 */
public final class DatabaseConfig {
    public static final String PREFIX = "SIPOLI_DB_";

    private final String host;
    private final int port;
    private final String dbName;
    private final String user;
    private final String password;
    private final String sslMode;

    public DatabaseConfig(String host, int port, String dbName, String user, String password, String sslMode) {
        this.host = host;
        this.port = port;
        this.dbName = dbName;
        this.user = user;
        this.password = password;
        this.sslMode = sslMode;
    }

    public static DatabaseConfig defaults() {
        return new DatabaseConfig("localhost", 5432, "db_sipoli", "postgres", "postgres", "prefer");
    }

    /** Baca konfigurasi dari .env dan environment variable sistem. */
    public static DatabaseConfig fromEnvironment() {
        return fromEnvironment(Env.load());
    }

    public static DatabaseConfig fromEnvironment(Env env) {
        DatabaseConfig base = defaults();
        return new DatabaseConfig(
                env.get(PREFIX + "HOST", base.host),
                env.getInt(PREFIX + "PORT", base.port),
                env.get(PREFIX + "NAME", base.dbName),
                env.get(PREFIX + "USER", base.user),
                env.get(PREFIX + "PASSWORD", base.password),
                env.get(PREFIX + "SSLMODE", base.sslMode));
    }

    public String jdbcUrl() {
        return "jdbc:postgresql://" + host + ":" + port + "/" + dbName + "?sslmode=" + sslMode;
    }

    public String host() { return host; }
    public int port() { return port; }
    public String dbName() { return dbName; }
    public String user() { return user; }
    public String password() { return password; }
    public String sslMode() { return sslMode; }
}
