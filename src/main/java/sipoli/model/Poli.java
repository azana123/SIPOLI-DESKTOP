package sipoli.model;

/** POLI: Umum, Gigi, Konseling. */
public class Poli {
    private int id;
    private String nama;
    private boolean butuhReservasi;
    private Integer kuotaHarian;
    private Integer durasiMenit;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public boolean isButuhReservasi() { return butuhReservasi; }
    public void setButuhReservasi(boolean butuhReservasi) { this.butuhReservasi = butuhReservasi; }
    public Integer getKuotaHarian() { return kuotaHarian; }
    public void setKuotaHarian(Integer kuotaHarian) { this.kuotaHarian = kuotaHarian; }
    public Integer getDurasiMenit() { return durasiMenit; }
    public void setDurasiMenit(Integer durasiMenit) { this.durasiMenit = durasiMenit; }
}
