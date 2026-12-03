package sipoli.model;

import java.time.LocalDate;

/** Inventaris obat; perubahan stok WAJIB lewat fn_ubah_stok(). */
public class Obat {
    private long id;
    private String kodeObat;
    private String namaObat;
    private String bentuk;
    private String satuan;
    private int stok;
    private int stokMinimum;
    private LocalDate tanggalKadaluarsa;
    private String keterangan;
    private boolean active = true;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getKodeObat() { return kodeObat; }
    public void setKodeObat(String kodeObat) { this.kodeObat = kodeObat; }
    public String getNamaObat() { return namaObat; }
    public void setNamaObat(String namaObat) { this.namaObat = namaObat; }
    public String getBentuk() { return bentuk; }
    public void setBentuk(String bentuk) { this.bentuk = bentuk; }
    public String getSatuan() { return satuan; }
    public void setSatuan(String satuan) { this.satuan = satuan; }
    public int getStok() { return stok; }
    public void setStok(int stok) { this.stok = stok; }
    public int getStokMinimum() { return stokMinimum; }
    public void setStokMinimum(int stokMinimum) { this.stokMinimum = stokMinimum; }
    public LocalDate getTanggalKadaluarsa() { return tanggalKadaluarsa; }
    public void setTanggalKadaluarsa(LocalDate tanggalKadaluarsa) { this.tanggalKadaluarsa = tanggalKadaluarsa; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
