package sipoli.ui.datamaster;

import sipoli.model.Actor;
import sipoli.model.Pasien;
import sipoli.service.DatamasterService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Data pasien: tambah cepat dari civitas, ubah kontak/golongan darah/alergi. */
public class PasienPanel extends JPanel {
    private static final String[] GOLDAR = {
            "", "A", "B", "AB", "O", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};

    private final DatamasterService service = new DatamasterService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<Pasien> data = new ArrayList<>();

    public PasienPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        JButton tambah = new JButton("Tambah pasien");
        JButton ubah = new JButton("Ubah data");
        JButton aktif = new JButton("Aktif / nonaktif");

        JPanel tombol = new JPanel();
        tombol.add(segarkan);
        tombol.add(tambah);
        tombol.add(ubah);
        tombol.add(aktif);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> muat());
        tambah.addActionListener(e -> dialogTambah());
        ubah.addActionListener(e -> dialogUbah());
        aktif.addActionListener(e -> aksiAktif());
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
        new UiTask<>(service::daftarPasien, this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<Pasien> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "NIM/NIP", "Nama", "JK", "Tgl lahir", "Status", "HP",
                        "Gol. darah", "Alergi", "Aktif"},
                data,
                p -> new Object[]{p.getId(), p.getNimNip(), p.getNama(), p.getJenisKelamin(),
                        p.getTanggalLahir(), p.getStatusCivitas(), p.getNoHp(),
                        p.getGolonganDarah(), p.getRiwayatAlergi(), p.isActive()}));
    }

    private Pasien pilihan() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris pasien terlebih dahulu.");
            return null;
        }
        return data.get(tabel.convertRowIndexToModel(baris));
    }

    private void dialogTambah() {
        JTextField nim = new JTextField();
        JTextField hp = new JTextField();
        JComboBox<String> goldar = new JComboBox<>(GOLDAR);
        JTextField alergi = new JTextField();

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("NIM/NIP civitas")); form.add(nim);
        form.add(new JLabel("No. HP")); form.add(hp);
        form.add(new JLabel("Golongan darah")); form.add(goldar);
        form.add(new JLabel("Riwayat alergi")); form.add(alergi);
        form.add(new JLabel(""));
        form.add(new JLabel("<html><i>Nama, JK, tanggal lahir, dan status diambil dari data civitas.</i></html>"));

        int pilihan = JOptionPane.showConfirmDialog(this, form, "Tambah pasien",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        Pasien p = new Pasien();
        p.setNimNip(nim.getText().trim());
        p.setNoHp(hp.getText());
        p.setGolonganDarah(nilaiCombo(goldar));
        p.setRiwayatAlergi(alergi.getText());
        jalankan(() -> service.simpanPasien(p, actor));
    }

    private void dialogUbah() {
        Pasien p = pilihan();
        if (p == null) return;

        JTextField hp = new JTextField(p.getNoHp() == null ? "" : p.getNoHp());
        JComboBox<String> goldar = new JComboBox<>(GOLDAR);
        goldar.setSelectedItem(p.getGolonganDarah() == null ? "" : p.getGolonganDarah());
        JTextField alergi = new JTextField(p.getRiwayatAlergi() == null ? "" : p.getRiwayatAlergi());

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("NIM/NIP")); form.add(new JLabel(p.getNimNip()));
        form.add(new JLabel("Nama")); form.add(new JLabel(p.getNama()));
        form.add(new JLabel("No. HP")); form.add(hp);
        form.add(new JLabel("Golongan darah")); form.add(goldar);
        form.add(new JLabel("Riwayat alergi")); form.add(alergi);

        int pilihan = JOptionPane.showConfirmDialog(this, form, "Ubah data pasien",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        p.setNoHp(hp.getText());
        p.setGolonganDarah(nilaiCombo(goldar));
        p.setRiwayatAlergi(alergi.getText());
        jalankan(() -> service.simpanPasien(p, actor));
    }

    private void aksiAktif() {
        Pasien p = pilihan();
        if (p == null) return;
        boolean baru = !p.isActive();
        if (!DialogUtil.konfirmasi(this, (baru ? "Aktifkan" : "Nonaktifkan") + " pasien ini?")) {
            return;
        }
        jalankan(() -> service.toggleActive("pasien", p.getId(), baru, actor));
    }

    private static String nilaiCombo(JComboBox<String> combo) {
        Object nilai = combo.getSelectedItem();
        return nilai == null ? "" : nilai.toString();
    }
}
