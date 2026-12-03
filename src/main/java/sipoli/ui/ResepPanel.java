package sipoli.ui;

import sipoli.model.Actor;
import sipoli.model.HasilPenyerahan;
import sipoli.model.PengaturanKlinik;
import sipoli.model.ResepDetailView;
import sipoli.model.ResepItemView;
import sipoli.model.ResepView;
import sipoli.service.ResepService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Antrean resep apotek.
 *
 * <p>Status {@code menunggu} hanya boleh berubah lewat tombol Siapkan/Batalkan.
 * Penyerahan obat memakai dialog per item supaya hanya obat yang benar-benar
 * diberikan dari stok klinik yang memotong stok. Sisanya menjadi resep luar
 * yang dapat dipratinjau dan dicetak ke printer sistem.</p>
 */
public class ResepPanel extends JPanel {
    private final ResepService service = new ResepService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<ResepView> data = new ArrayList<>();

    public ResepPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        JButton siapkan = new JButton("Siapkan");
        JButton batalkan = new JButton("Batalkan");
        JButton serahkan = new JButton("Proses penyerahan");
        JButton cetak = new JButton("Cetak resep luar");

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tombol.add(segarkan);
        tombol.add(siapkan);
        tombol.add(batalkan);
        tombol.add(serahkan);
        tombol.add(cetak);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> muat());
        siapkan.addActionListener(e -> ubah("disiapkan"));
        batalkan.addActionListener(e -> ubah("dibatalkan"));
        serahkan.addActionListener(e -> aksiSerahkan());
        cetak.addActionListener(e -> aksiCetak());
        muat();
    }

    private void ubah(String status) {
        ResepView r = pilihan();
        if (r == null) return;

        String catatan = null;
        if ("dibatalkan".equals(status)) {
            if (!DialogUtil.konfirmasi(this,
                    "Batalkan seluruh resep ini? Item yang belum diserahkan akan ikut dibatalkan.")) {
                return;
            }
            catatan = DialogUtil.input(this, "Alasan pembatalan (opsional):");
            if (catatan == null) return;
            if (catatan.isBlank()) catatan = null;
        }

        String catatanAkhir = catatan;
        new UiTask<>(() -> {
            service.ubahStatus(r.permintaanId(), status, catatanAkhir, actor);
            return null;
        }, v -> muat(), e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void aksiSerahkan() {
        ResepView r = pilihan();
        if (r == null) return;
        new UiTask<>(() -> service.detail(r.permintaanId()),
                this::dialogPenyerahan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void dialogPenyerahan(ResepDetailView detail) {
        if ("diserahkan".equals(detail.status()) || "dibatalkan".equals(detail.status())) {
            DialogUtil.info(this, "Resep ini sudah selesai atau dibatalkan.");
            return;
        }

        boolean adaMenunggu = detail.items().stream()
                .anyMatch(i -> "menunggu".equals(i.statusItem()));
        if (!adaMenunggu) {
            DialogUtil.info(this, "Semua item resep ini sudah diproses.");
            return;
        }

        Map<Long, JCheckBox> pilihan = new LinkedHashMap<>();
        JPanel daftarItem = new JPanel(new GridLayout(0, 1, 4, 4));
        for (ResepItemView item : detail.items()) {
            if ("dibatalkan".equals(item.statusItem())) {
                continue;
            }
            JCheckBox kotak = new JCheckBox(labelItem(item), item.bisaDiserahkan());
            kotak.setEnabled(item.bisaDiserahkan());
            pilihan.put(item.id(), kotak);
            daftarItem.add(kotak);
        }

        JTextField catatan = new JTextField(
                detail.catatanApotek() == null ? "" : detail.catatanApotek());
        JPanel isi = new JPanel(new BorderLayout(0, 8));
        isi.add(new JLabel("<html><b>" + detail.kodeResep() + " — "
                + detail.namaPasien() + "</b><br>Centang obat yang diserahkan dari stok klinik. "
                + "Item yang tidak dicentang akan ditandai sebagai resep obat luar.</html>"),
                BorderLayout.NORTH);
        isi.add(new JScrollPane(daftarItem), BorderLayout.CENTER);
        JPanel bawah = new JPanel(new BorderLayout(4, 4));
        bawah.add(new JLabel("Catatan apotek (opsional):"), BorderLayout.NORTH);
        bawah.add(catatan, BorderLayout.CENTER);
        isi.add(bawah, BorderLayout.SOUTH);
        isi.setPreferredSize(new Dimension(580, 340));

        int pilih = JOptionPane.showConfirmDialog(this, isi, "Proses penyerahan resep",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilih != JOptionPane.OK_OPTION) {
            return;
        }

        Set<Long> diserahkan = pilihan.entrySet().stream()
                .filter(e -> e.getValue().isSelected())
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        String pesan = diserahkan.isEmpty()
                ? "Tidak ada obat yang diserahkan dari stok klinik. Semua item akan menjadi resep luar. Lanjutkan?"
                : "Serahkan " + diserahkan.size()
                        + " item dari stok klinik? Item lain akan menjadi resep luar.";
        if (!DialogUtil.konfirmasi(this, pesan)) {
            return;
        }

        String catatanAkhir = catatan.getText().isBlank() ? null : catatan.getText().trim();
        new UiTask<>(() -> service.prosesPenyerahan(
                        detail.permintaanId(), diserahkan, catatanAkhir, actor),
                hasil -> {
                    DialogUtil.info(this, pesanHasil(hasil));
                    muat();
                },
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void aksiCetak() {
        ResepView r = pilihan();
        if (r == null) return;
        new UiTask<>(() -> new DataCetak(service.detail(r.permintaanId()),
                        service.pengaturanKlinik()),
                this::pratinjauCetak,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void pratinjauCetak(DataCetak data) {
        ResepDetailView resep = data.resep();
        if (resep.itemPerluLuar().isEmpty()) {
            DialogUtil.info(this, "Tidak ada obat luar pada resep ini. "
                    + "Semua item sudah diserahkan dari stok klinik.");
            return;
        }

        String teks = ResepCetak.teks(resep, data.klinik());
        JTextArea pratinjau = new JTextArea(teks);
        pratinjau.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        pratinjau.setEditable(false);
        pratinjau.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        pratinjau.setCaretPosition(0);

        JScrollPane gulir = new JScrollPane(pratinjau);
        gulir.setPreferredSize(new Dimension(600, 420));
        Object[] opsi = {"Cetak", "Tutup"};
        int pilih = JOptionPane.showOptionDialog(this, gulir,
                "Pratinjau resep luar " + resep.kodeResep(),
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, opsi, opsi[0]);
        if (pilih != 0) {
            return;
        }
        if (!cetakKePrinter("Resep " + resep.kodeResep(), teks)) {
            return;
        }

        new UiTask<>(() -> {
            service.catatCetak(resep.permintaanId(), actor);
            return null;
        }, v -> {
            DialogUtil.info(this, "Resep luar berhasil dicetak dan aktivitas cetak tercatat.");
            muat();
        }, e -> DialogUtil.error(this,
                "Resep tercetak, tetapi pencatatan cetak gagal: " + e.getMessage())).execute();
    }

    private boolean cetakKePrinter(String judul, String teks) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(judul);
        job.setPrintable((g, format, halaman) -> gambarHalaman(g, format, teks, halaman));
        if (!job.printDialog()) {
            return false;
        }
        try {
            job.print();
            return true;
        } catch (PrinterException e) {
            DialogUtil.error(this, "Gagal mencetak: " + e.getMessage());
            return false;
        }
    }

    private static int gambarHalaman(Graphics graphics, PageFormat format, String teks, int halaman) {
        if (halaman < 0) {
            return Printable.NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(format.getImageableX(), format.getImageableY());
            Font font = new Font(Font.MONOSPACED, Font.PLAIN, 10);
            g.setFont(font);
            FontMetrics fm = g.getFontMetrics();
            String[] baris = teks.split("\n", -1);
            int perHalaman = Math.max(1, (int) (format.getImageableHeight() / fm.getHeight()));
            int mulai = halaman * perHalaman;
            if (mulai >= baris.length) {
                return Printable.NO_SUCH_PAGE;
            }
            int y = fm.getAscent();
            for (int i = mulai; i < Math.min(baris.length, mulai + perHalaman); i++) {
                g.drawString(baris[i], 0, y);
                y += fm.getHeight();
            }
            return Printable.PAGE_EXISTS;
        } finally {
            g.dispose();
        }
    }

    private void muat() {
        new UiTask<>(service::daftar, this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<ResepView> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "Kode", "Pasien", "Dokter", "Status", "Jumlah obat",
                        "Perlu luar", "Dibuat"},
                data,
                r -> new Object[]{r.permintaanId(), r.kodeResep(), r.pasien(), r.dokter(),
                        statusTeks(r.status()), r.jumlahObat(), r.jumlahLuar(), r.createdAt()}));
    }

    private ResepView pilihan() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris resep terlebih dahulu.");
            return null;
        }
        return data.get(tabel.convertRowIndexToModel(baris));
    }

    private static String labelItem(ResepItemView item) {
        String jumlah = item.jumlah() + " " + nilai(item.satuanItem());
        String status = switch (item.statusItem()) {
            case "diserahkan" -> "sudah diserahkan";
            case "perlu_luar" -> "perlu resep luar";
            case "ditebus_luar" -> "sudah ditebus di luar";
            case "dibatalkan" -> "dibatalkan";
            default -> keteranganStok(item);
        };
        return nilai(item.namaItem()) + " — " + jumlah + " (" + status + ")";
    }

    private static String keteranganStok(ResepItemView item) {
        return switch (item.ketersediaan()) {
            case "tersedia" -> "stok " + item.stokSaatIni();
            case "kurang" -> "stok " + item.stokSaatIni() + ", kurang dari jumlah";
            case "habis" -> "stok habis";
            case "kadaluarsa" -> "obat kadaluarsa";
            case "nonaktif" -> "obat nonaktif";
            case "tidak_ditemukan" -> "obat tidak ditemukan";
            case "obat_luar" -> "obat luar";
            default -> nilai(item.ketersediaan());
        };
    }

    private static String pesanHasil(HasilPenyerahan hasil) {
        if (hasil.jumlahPerluLuar() == 0) {
            return hasil.jumlahDiserahkan() + " item diserahkan dari stok klinik. "
                    + "Tidak ada obat luar yang perlu dicetak.";
        }
        return hasil.jumlahDiserahkan() + " item diserahkan dari stok klinik. "
                + hasil.jumlahPerluLuar() + " item menjadi resep obat luar dan siap dicetak.";
    }

    private static String statusTeks(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case "menunggu" -> "Menunggu";
            case "disiapkan" -> "Disiapkan";
            case "diserahkan" -> "Diserahkan";
            case "dibatalkan" -> "Dibatalkan";
            default -> status;
        };
    }

    private static String nilai(String teks) {
        return teks == null || teks.isBlank() ? "-" : teks.trim();
    }

    private record DataCetak(ResepDetailView resep, PengaturanKlinik klinik) { }
}
