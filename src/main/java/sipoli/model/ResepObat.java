package sipoli.model;

/** Detail obat per pemeriksaan. Insert memicu pemotongan stok di database. */
public class ResepObat {
    private long id;
    private long pemeriksaanId;
    private long obatId;
    private int jumlah;
    private String aturanPakai;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPemeriksaanId() { return pemeriksaanId; }
    public void setPemeriksaanId(long pemeriksaanId) { this.pemeriksaanId = pemeriksaanId; }
    public long getObatId() { return obatId; }
    public void setObatId(long obatId) { this.obatId = obatId; }
    public int getJumlah() { return jumlah; }
    public void setJumlah(int jumlah) { this.jumlah = jumlah; }
    public String getAturanPakai() { return aturanPakai; }
    public void setAturanPakai(String aturanPakai) { this.aturanPakai = aturanPakai; }
}
