package sipoli.model;

import java.time.Instant;

/** Daftar permintaan obat (resep) di apotek. */
public record ResepView(
        long permintaanId,
        String kodeResep,
        String status,
        Instant createdAt,
        Instant waktuDiserahkan,
        String pasien,
        String nimNip,
        String dokter,
        int jumlahObat,
        int jumlahLuar) {
}
