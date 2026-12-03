package sipoli.ui;

import sipoli.model.Actor;
import sipoli.model.Obat;
import sipoli.service.ObatService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Inventaris obat & penyesuaian stok lewat function database. */
public class ObatPanel extends JPanel {
    private final ObatService service = new ObatService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<Obat> data = new ArrayList<>();

    public ObatPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        JButton tambah = new JButton("Tambah obat");
        JButton masukStok = new JButton("Tambah stok");
        JButton keluarStok = new JButton("Kurang stok");
        JButton aktif = new JButton("Aktif / nonaktif");

        JPanel tombol = new JPanel();
        tombol.add(segarkan);
        tombol.add(tambah);
        tombol.add(masukStok);
        tombol.add(keluarStok);
        tombol.add(aktif);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> muat());
        tambah.addActionListener(e -> dialogTambah());
        masukStok.addActionListener(e -> dialogStok(true));
        keluarStok.addActionListener(e -> dialogStok(false));
        aktif.addActionListener(e -> {
            Obat o = pilihan();
            if (o != null) {
                jalankan(() -> service.toggleActive(o.getId(), !o.isActive(), actor));
            }
        });
        muat();
    }

    private interface Aksi {
        void jalankan() throws Exception;
    }

    private void jalankan(Aksi aksi) {
        new UiTask<>(() -> {
            aksi.jalankan();
            return null;
        }, v -> muat(), e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void muat() {
        new UiTask<>(service::daftar, this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<Obat> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "Kode", "Nama obat", "Satuan", "Stok", "Minimum", "Aktif"},
                data,
                o -> new Object[]{o.getId(), o.getKodeObat(), o.getNamaObat(), o.getSatuan(),
                        o.getStok(), o.getStokMinimum(), o.isActive()}));
    }

    private Obat pilihan() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris obat terlebih dahulu.");
            return null;
        }
        return data.get(tabel.convertRowIndexToModel(baris));
    }

    private void dialogStok(boolean tambah) {
        Obat o = pilihan();
        if (o == null) return;
        Integer jumlah = DialogUtil.inputAngka(this,
                "Jumlah yang ingin di-" + (tambah ? "tambahkan" : "kurangi") + ":");
        if (jumlah == null || jumlah <= 0) return;
        String keterangan = DialogUtil.input(this, "Keterangan (opsional):");
        final String ket = keterangan == null ? "" : keterangan.trim();
        if (tambah) {
            jalankan(() -> service.tambahStok(o.getId(), jumlah, actor, ket));
        } else {
            jalankan(() -> service.kurangStok(o.getId(), jumlah, actor, ket));
        }
    }

    private void dialogTambah() {
        JTextField kode = new JTextField();
        JTextField nama = new JTextField();
        JTextField satuan = new JTextField("strip");
        JTextField minimum = new JTextField("0");
        JTextField stokAwal = new JTextField("0");

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Kode obat")); form.add(kode);
        form.add(new JLabel("Nama obat")); form.add(nama);
        form.add(new JLabel("Satuan")); form.add(satuan);
        form.add(new JLabel("Stok minimum")); form.add(minimum);
        form.add(new JLabel("Stok awal")); form.add(stokAwal);

        int pilihan = JOptionPane.showConfirmDialog(this, form, "Tambah obat",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;
        try {
            Obat o = new Obat();
            o.setKodeObat(kode.getText().trim());
            o.setNamaObat(nama.getText().trim());
            o.setSatuan(satuan.getText().trim());
            o.setStokMinimum(Integer.parseInt(minimum.getText().trim()));
            o.setActive(true);
            int awal = Integer.parseInt(stokAwal.getText().trim());
            jalankan(() -> service.tambahObat(o, awal, actor));
        } catch (RuntimeException e) {
            DialogUtil.error(this, "Periksa kembali field yang diisi.");
        }
    }
}
