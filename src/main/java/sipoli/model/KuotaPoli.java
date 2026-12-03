package sipoli.model;

import java.time.LocalTime;

/** Ringkasan keterisian kuota per poli pada satu jadwal. */
public record KuotaPoli(String poli, LocalTime jamMulai, int kuota, int terpakai) {
}
