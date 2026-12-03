package sipoli.ui.datamaster;

import sipoli.model.Actor;
import sipoli.model.Poli;
import sipoli.service.DatamasterService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Data poli layanan. Hanya Super Admin yang boleh menambah/mengubah. */
public class PoliPanel extends JPanel {
    private final DatamasterService service = new DatamasterService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<Poli> data = new ArrayList<>();
    private final JButton tambah = new JButton("Tambah poli");
    private final JButton ubah = new JButton("Ubah poli");

    public PoliPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        tambah.setEnabled(false);
        ubah.setEnabled(false);

        JPanel tombol = new JPanel();
        tombol.add(segarkan);
        tombol.add(tambah);
        tombol.add(ubah);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> muat());
        tambah.addActionListener(e -> dialogTambah());
        ubah.addActionListener(e -> dialogUbah());
        muatHak();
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

    private void muatHak() {
        new UiTask<>(() -> service.isSuperAdmin(actor),
                boleh -> {
                    tambah.setEnabled(boleh);
                    ubah.setEnabled(boleh);
                },
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void muat() {
        new UiTask<>(service::daftarPoli, this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<Poli> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "Nama poli", "Butuh reservasi", "Kuota harian", "Durasi (menit)"},
                data,
                p -> new Object[]{p.getId(), p.getNama(), p.isButuhReservasi(),
                        p.getKuotaHarian(), p.getDurasiMenit()}));
    }

    private Poli pilihan() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris poli terlebih dahulu.");
            return null;
        }
        return data.get(tabel.convertRowIndexToModel(baris));
    }

    private void dialogTambah() {
        JTextField nama = new JTextField();
        JCheckBox butuh = new JCheckBox("Perlu reservasi");
        JTextField kuota = new JTextField("5");
        JTextField durasi = new JTextField("30");
        kuota.setEnabled(false);
        butuh.addItemListener(e -> kuota.setEnabled(butuh.isSelected()));

        JPanel form = formPoli(nama, butuh, kuota, durasi);
        int pilihan = JOptionPane.showConfirmDialog(this, form, "Tambah poli",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        Poli p = new Poli();
        if (!isiPoli(p, nama, butuh, kuota, durasi)) return;
        jalankan(() -> service.simpanPoli(p, actor));
    }

    private void dialogUbah() {
        Poli terpilih = pilihan();
        if (terpilih == null) return;

        JTextField nama = new JTextField(terpilih.getNama());
        JCheckBox butuh = new JCheckBox("Perlu reservasi", terpilih.isButuhReservasi());
        JTextField kuota = new JTextField(terpilih.getKuotaHarian() == null
                ? "" : String.valueOf(terpilih.getKuotaHarian()));
        JTextField durasi = new JTextField(terpilih.getDurasiMenit() == null
                ? "" : String.valueOf(terpilih.getDurasiMenit()));
        kuota.setEnabled(butuh.isSelected());
        butuh.addItemListener(e -> kuota.setEnabled(butuh.isSelected()));

        JPanel form = formPoli(nama, butuh, kuota, durasi);
        int pilihan = JOptionPane.showConfirmDialog(this, form, "Ubah poli",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        Poli p = new Poli();
        p.setId(terpilih.getId());
        if (!isiPoli(p, nama, butuh, kuota, durasi)) return;
        jalankan(() -> service.simpanPoli(p, actor));
    }

    private JPanel formPoli(JTextField nama, JCheckBox butuh, JTextField kuota, JTextField durasi) {
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Nama poli")); form.add(nama);
        form.add(new JLabel("Reservasi")); form.add(butuh);
        form.add(new JLabel("Kuota harian")); form.add(kuota);
        form.add(new JLabel("Durasi per pasien (menit)")); form.add(durasi);
        return form;
    }

    private boolean isiPoli(Poli p, JTextField nama, JCheckBox butuh,
                            JTextField kuota, JTextField durasi) {
        try {
            p.setNama(nama.getText());
            p.setButuhReservasi(butuh.isSelected());
            p.setKuotaHarian(butuh.isSelected() ? angkaOpsional(kuota) : null);
            p.setDurasiMenit(angkaOpsional(durasi));
            return true;
        } catch (NumberFormatException e) {
            DialogUtil.error(this, "Kuota dan durasi harus berupa angka.");
            return false;
        }
    }

    private static Integer angkaOpsional(JTextField field) {
        String teks = field.getText().trim();
        return teks.isEmpty() ? null : Integer.valueOf(teks);
    }
}
