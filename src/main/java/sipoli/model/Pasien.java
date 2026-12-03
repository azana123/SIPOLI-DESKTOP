package sipoli.model;

import java.time.LocalDate;

/** Data pasien; user_id nullable untuk pasien walk-in. */
public class Pasien {
    private long id;
    private Long userId;
    private String nimNip;
    private String nama;
    private char jenisKelamin;
    private LocalDate tanggalLahir;
    private String noHp;
    private String statusCivitas;
    private String golonganDarah;
    private String riwayatAlergi;
    private boolean active = true;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getNimNip() { return nimNip; }
    public void setNimNip(String nimNip) { this.nimNip = nimNip; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public char getJenisKelamin() { return jenisKelamin; }
    public void setJenisKelamin(char jenisKelamin) { this.jenisKelamin = jenisKelamin; }
    public LocalDate getTanggalLahir() { return tanggalLahir; }
    public void setTanggalLahir(LocalDate tanggalLahir) { this.tanggalLahir = tanggalLahir; }
    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) { this.noHp = noHp; }
    public String getStatusCivitas() { return statusCivitas; }
    public void setStatusCivitas(String statusCivitas) { this.statusCivitas = statusCivitas; }
    public String getGolonganDarah() { return golonganDarah; }
    public void setGolonganDarah(String golonganDarah) { this.golonganDarah = golonganDarah; }
    public String getRiwayatAlergi() { return riwayatAlergi; }
    public void setRiwayatAlergi(String riwayatAlergi) { this.riwayatAlergi = riwayatAlergi; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
