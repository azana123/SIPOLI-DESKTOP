package sipoli.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** DTO baca untuk tabel Jadwal: menggabungkan jadwal + poli + dokter + terpakai. */
public record JadwalView(
        long id,
        int poliId,
        Long dokterId,
        String poli,
        String dokter,
        LocalDate tanggal,
        LocalTime jamMulai,
        LocalTime jamSelesai,
        Integer kuota,
        int terpakai,
        String status,
        String statusEfektif,
        boolean dipublikasi) {
}
