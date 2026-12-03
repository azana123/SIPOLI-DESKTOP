package sipoli.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** Jadwal praktik per tanggal. kuota NULL untuk poli umum. */
public class Jadwal {
    private long id;
    private int poliId;
    private Long dokterId;
    private LocalDate tanggal;
    private LocalTime jamMulai;
    private LocalTime jamSelesai;
    private Integer kuota;
    private String status = "buka";
    private boolean dipublikasi;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public int getPoliId() { return poliId; }
    public void setPoliId(int poliId) { this.poliId = poliId; }
    public Long getDokterId() { return dokterId; }
    public void setDokterId(Long dokterId) { this.dokterId = dokterId; }
    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }
    public LocalTime getJamMulai() { return jamMulai; }
    public void setJamMulai(LocalTime jamMulai) { this.jamMulai = jamMulai; }
    public LocalTime getJamSelesai() { return jamSelesai; }
    public void setJamSelesai(LocalTime jamSelesai) { this.jamSelesai = jamSelesai; }
    public Integer getKuota() { return kuota; }
    public void setKuota(Integer kuota) { this.kuota = kuota; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isDipublikasi() { return dipublikasi; }
    public void setDipublikasi(boolean dipublikasi) { this.dipublikasi = dipublikasi; }
}
