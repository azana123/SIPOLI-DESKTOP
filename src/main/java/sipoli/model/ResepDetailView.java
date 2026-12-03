package sipoli.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Header + item resep untuk dialog penyerahan dan cetak resep luar. */
public record ResepDetailView(
        long permintaanId,
        String kodeResep,
        String status,
        Instant createdAt,
        Instant waktuDiserahkan,
        Instant dicetakAt,
        int jumlahCetak,
        String namaAdmin,
        long pemeriksaanId,
        LocalDate tanggal,
        String diagnosa,
        String catatanDokter,
        long pasienId,
        String namaPasien,
        String nimNip,
        String riwayatAlergi,
        String namaDokter,
        String noStr,
        String namaPoli,
        String catatanApotek,
        List<ResepItemView> items) {

    public List<ResepItemView> itemPerluLuar() {
        return items.stream()
                .filter(i -> "perlu_luar".equals(i.statusItem()) || "ditebus_luar".equals(i.statusItem()))
                .toList();
    }

    public ResepDetailView withItems(List<ResepItemView> daftarItem) {
        return new ResepDetailView(permintaanId, kodeResep, status, createdAt, waktuDiserahkan,
                dicetakAt, jumlahCetak, namaAdmin, pemeriksaanId, tanggal, diagnosa, catatanDokter,
                pasienId, namaPasien, nimNip, riwayatAlergi, namaDokter, noStr, namaPoli,
                catatanApotek, daftarItem);
    }
}
