package sipoli.ui;

import sipoli.model.PengaturanKlinik;
import sipoli.model.ResepDetailView;
import sipoli.model.ResepItemView;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Menyusun teks resep luar dan mengirimkannya ke printer sistem. */
final class ResepCetak {
    private static final DateTimeFormatter TANGGAL =
            DateTimeFormatter.ofPattern("dd MMMM yyyy", new Locale("id", "ID"));
    private static final String GARIS =
            "============================================================";
    private static final String GARIS_TIPIS =
            "------------------------------------------------------------";

    private ResepCetak() { }

    static String teks(ResepDetailView resep, PengaturanKlinik klinik) {
        StringBuilder t = new StringBuilder();
        t.append(nilai(klinik.nama())).append('\n');
        if (ada(klinik.alamat())) {
            t.append(klinik.alamat().trim()).append('\n');
        }
        String kontak = gabung(klinik.telepon(), klinik.email());
        if (!kontak.isEmpty()) {
            t.append(kontak).append('\n');
        }
        t.append('\n').append(GARIS).append('\n');
        t.append("RESEP OBAT LUAR\n");
        t.append(GARIS).append('\n');
        t.append("No. Resep : ").append(nilai(resep.kodeResep())).append('\n');
        t.append("Tanggal   : ").append(tanggal(resep)).append('\n');
        t.append("Pasien    : ").append(nilai(resep.namaPasien()));
        if (ada(resep.nimNip())) {
            t.append(" (").append(resep.nimNip().trim()).append(')');
        }
        t.append('\n');
        t.append("Alergi    : ").append(nilai(resep.riwayatAlergi())).append('\n');
        t.append("Poli      : ").append(nilai(resep.namaPoli())).append('\n');
        t.append("Dokter    : ").append(nilai(resep.namaDokter())).append('\n');
        if (ada(resep.noStr())) {
            t.append("No. STR   : ").append(resep.noStr().trim()).append('\n');
        }
        if (ada(resep.diagnosa())) {
            t.append("Diagnosa  : ").append(resep.diagnosa().trim()).append('\n');
        }
        t.append(GARIS_TIPIS).append('\n');
        t.append("Obat yang perlu ditebus di apotek luar:\n\n");

        List<ResepItemView> item = resep.itemPerluLuar();
        int nomor = 1;
        for (ResepItemView i : item) {
            t.append(nomor++).append(". ").append(nilai(i.namaItem()))
                    .append("  ").append(i.jumlah()).append(' ')
                    .append(nilai(i.satuanItem())).append('\n');
            if (ada(i.aturanPakai())) {
                t.append("   Aturan pakai: ").append(i.aturanPakai().trim()).append('\n');
            }
            t.append('\n');
        }

        if (ada(resep.catatanDokter())) {
            t.append(GARIS_TIPIS).append('\n');
            t.append("Catatan dokter: ").append(resep.catatanDokter().trim()).append('\n');
        }
        if (ada(resep.catatanApotek())) {
            t.append("Catatan apotek: ").append(resep.catatanApotek().trim()).append('\n');
        }

        t.append(GARIS).append('\n');
        t.append(nilai(klinik.kota())).append(", ").append(tanggal(resep)).append('\n');
        t.append("Dokter pemeriksa\n\n\n");
        t.append(nilai(resep.namaDokter())).append('\n');
        if (ada(resep.noStr())) {
            t.append("STR: ").append(resep.noStr().trim()).append('\n');
        }
        if (ada(klinik.catatan())) {
            t.append(GARIS_TIPIS).append('\n');
            t.append(klinik.catatan().trim()).append('\n');
        }
        if (resep.jumlahCetak() > 0) {
            t.append("Cetak ke-").append(resep.jumlahCetak() + 1).append('\n');
        }
        return t.toString();
    }

    private static String tanggal(ResepDetailView resep) {
        return resep.createdAt() == null
                ? "-"
                : resep.createdAt().atZone(ZoneId.of("Asia/Jakarta"))
                        .toLocalDate().format(TANGGAL);
    }

    private static String gabung(String telepon, String email) {
        StringBuilder hasil = new StringBuilder();
        if (ada(telepon)) {
            hasil.append("Telp. ").append(telepon.trim());
        }
        if (ada(email)) {
            if (hasil.length() > 0) {
                hasil.append(" | ");
            }
            hasil.append(email.trim());
        }
        return hasil.toString();
    }

    private static String nilai(String teks) {
        return ada(teks) ? teks.trim() : "-";
    }

    private static boolean ada(String teks) {
        return teks != null && !teks.isBlank();
    }
}
