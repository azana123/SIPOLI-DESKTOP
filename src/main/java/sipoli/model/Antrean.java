package sipoli.model;

import java.time.Instant;
import java.time.LocalDate;

/** Antrean semua poli. no_antrean diisi trigger, kirim 0 saat insert. */
public class Antrean {
    private long id;
    private LocalDate tanggal;
    private int noAntrean;
    private long pasienId;
    private int poliId;
    private Long jadwalId;
    private Long reservasiId;
    private Long adminId;
    private Long dokterId;
    private String status = "menunggu";
    private Instant waktuDaftar;
    private Instant waktuMulai;
    private Instant waktuSelesai;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }
    public int getNoAntrean() { return noAntrean; }
    public void setNoAntrean(int noAntrean) { this.noAntrean = noAntrean; }
    public long getPasienId() { return pasienId; }
    public void setPasienId(long pasienId) { this.pasienId = pasienId; }
    public int getPoliId() { return poliId; }
    public void setPoliId(int poliId) { this.poliId = poliId; }
    public Long getJadwalId() { return jadwalId; }
    public void setJadwalId(Long jadwalId) { this.jadwalId = jadwalId; }
    public Long getReservasiId() { return reservasiId; }
    public void setReservasiId(Long reservasiId) { this.reservasiId = reservasiId; }
    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }
    public Long getDokterId() { return dokterId; }
    public void setDokterId(Long dokterId) { this.dokterId = dokterId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getWaktuDaftar() { return waktuDaftar; }
    public void setWaktuDaftar(Instant waktuDaftar) { this.waktuDaftar = waktuDaftar; }
    public Instant getWaktuMulai() { return waktuMulai; }
    public void setWaktuMulai(Instant waktuMulai) { this.waktuMulai = waktuMulai; }
    public Instant getWaktuSelesai() { return waktuSelesai; }
    public void setWaktuSelesai(Instant waktuSelesai) { this.waktuSelesai = waktuSelesai; }
}
