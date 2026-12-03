package sipoli.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/** Daftar reservasi Konseling yang menunggu respons kehadiran. */
public record KonfirmasiView(
        long reservasiId,
        String noReservasi,
        String status,
        String pasien,
        String nimNip,
        String noHp,
        LocalDate tanggal,
        LocalTime jamMulai,
        LocalTime jamSelesai,
        String dokter,
        Instant konfirmasiDimintaAt,
        Instant dikonfirmasiAt) {
}
