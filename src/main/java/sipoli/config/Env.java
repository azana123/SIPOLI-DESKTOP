package sipoli.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pemuat file {@code .env} untuk aplikasi desktop.
 *
 * <p>Urutan pencarian file: system property {@code sipoli.envFile}, environment
 * {@code SIPOLI_ENV_FILE}, lalu {@code PBO/.env} (bila dijalankan dari root
 * repository), {@code .env} di direktori kerja, dan {@code ../.env}. Nilai
 * environment variable sistem selalu menang atas isi file, sehingga deployment
 * bisa menimpa konfigurasi tanpa mengubah file.</p>
 *
 * <p>Format yang didukung: {@code KUNCI=nilai}, komentar {@code #}, awalan
 * {@code export}, dan nilai berkutip satu/dua. Variabel tidak diperluas.</p>
 */
public final class Env {
    private static final String[] LOKASI_DEFAULT = {"PBO/.env", ".env", "../.env"};

    private final Map<String, String> values;

    public Env(Map<String, String> values) {
        this.values = Map.copyOf(values);
    }

    /** Muat konfigurasi dari file .env yang ditemukan, atau kosong bila tidak ada. */
    public static Env load() {
        Path eksplisit = fileEksplisit();
        if (eksplisit != null) {
            return new Env(baca(eksplisit));
        }
        for (String kandidat : LOKASI_DEFAULT) {
            Path path = Path.of(kandidat);
            if (Files.isRegularFile(path)) {
                return new Env(baca(path));
            }
        }
        return new Env(Map.of());
    }

    private static Path fileEksplisit() {
        String dariProperti = System.getProperty("sipoli.envFile");
        if (dariProperti != null && !dariProperti.isBlank()) {
            return Path.of(dariProperti.trim());
        }
        String dariEnvironment = System.getenv("SIPOLI_ENV_FILE");
        if (dariEnvironment != null && !dariEnvironment.isBlank()) {
            return Path.of(dariEnvironment.trim());
        }
        return null;
    }

    private static Map<String, String> baca(Path path) {
        try {
            return parse(Files.readAllLines(path));
        } catch (IOException e) {
            return Map.of();
        }
    }

    /** Baca pasangan kunci=nilai dari baris file .env. */
    public static Map<String, String> parse(List<String> baris) {
        Map<String, String> hasil = new LinkedHashMap<>();
        for (String mentah : baris) {
            String line = mentah.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("export ")) {
                line = line.substring("export ".length()).trim();
            }
            int samaDengan = line.indexOf('=');
            if (samaDengan <= 0) {
                continue;
            }
            String key = line.substring(0, samaDengan).trim();
            if (!key.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                continue;
            }
            hasil.put(key, bersihkanNilai(line.substring(samaDengan + 1)));
        }
        return hasil;
    }

    private static String bersihkanNilai(String nilai) {
        String v = nilai.trim();
        if (v.length() >= 2) {
            char awal = v.charAt(0);
            char akhir = v.charAt(v.length() - 1);
            if ((awal == '"' && akhir == '"') || (awal == '\'' && akhir == '\'')) {
                return v.substring(1, v.length() - 1);
            }
        }
        int komentar = v.indexOf(" #");
        if (komentar >= 0) {
            v = v.substring(0, komentar);
        }
        return v.trim();
    }

    /** Nilai environment sistem, lalu isi .env, lalu fallback. */
    public String get(String key, String fallback) {
        String dariSistem = System.getenv(key);
        if (dariSistem != null && !dariSistem.isBlank()) {
            return dariSistem;
        }
        String dariFile = values.get(key);
        if (dariFile == null || dariFile.isBlank()) {
            return fallback;
        }
        return dariFile;
    }

    public String get(String key) {
        return get(key, null);
    }

    public int getInt(String key, int fallback) {
        String nilai = get(key);
        if (nilai == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(nilai.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean getBoolean(String key, boolean fallback) {
        String nilai = get(key);
        if (nilai == null) {
            return fallback;
        }
        return switch (nilai.trim().toLowerCase()) {
            case "1", "true", "ya", "yes", "on" -> true;
            case "0", "false", "tidak", "no", "off" -> false;
            default -> fallback;
        };
    }
}
