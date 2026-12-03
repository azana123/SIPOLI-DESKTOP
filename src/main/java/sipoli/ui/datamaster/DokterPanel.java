package sipoli.ui.datamaster;

import sipoli.model.Actor;
import sipoli.model.Dokter;
import sipoli.model.DokterView;
import sipoli.model.Poli;
import sipoli.service.DatamasterService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Data dokter/psikolog beserta akun login-nya. */
public class DokterPanel extends JPanel {
    private static final String[] PROFESI = {"dokter umum", "dokter gigi", "psikolog"};

    private final DatamasterService service = new DatamasterService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<DokterView> data = new ArrayList<>();
    private final List<Poli> daftarPoli = new ArrayList<>();

    public DokterPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        JButton tambah = new JButton("Tambah dokter");
        JButton ubah = new JButton("Ubah data");
        JButton aktif = new JButton("Aktif / nonaktif");

        JPanel tombol = new JPanel();
        tombol.add(segarkan);
        tombol.add(tambah);
        tombol.add(ubah);
        tombol.add(aktif);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> {
            muatPoli();
            muat();
        });
        tambah.addActionListener(e -> dialogTambah());
        ubah.addActionListener(e -> dialogUbah());
        aktif.addActionListener(e -> aksiAktif());
        muatPoli();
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
        new UiTask<>(service::daftarDokter, this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void muatPoli() {
        new UiTask<>(service::daftarPoli, baris -> {
            daftarPoli.clear();
            daftarPoli.addAll(baris);
        }, e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<DokterView> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "Nama", "Username", "Email", "Verifikasi", "Poli", "Profesi",
                        "No. STR", "HP", "Aktif"},
                data,
                d -> new Object[]{d.id(), d.nama(), d.username(), email(d.email()),
                        d.emailVerified() ? "Terverifikasi" : "Belum", d.poli(), d.profesi(),
                        d.noStr(), d.noHp(), d.active()}));
    }

    private DokterView pilihan() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris dokter terlebih dahulu.");
            return null;
        }
        return data.get(tabel.convertRowIndexToModel(baris));
    }

    private void dialogTambah() {
        if (!poliSiap()) return;

        JTextField nama = new JTextField();
        JTextField username = new JTextField();
        JTextField email = new JTextField();
        JPasswordField password = new JPasswordField();
        JComboBox<String> poli = new JComboBox<>(namaPoli());
        JComboBox<String> profesi = new JComboBox<>(PROFESI);
        JTextField noStr = new JTextField();
        JTextField noHp = new JTextField();

        JPanel form = formDokter(nama, username, email, password, poli, profesi, noStr, noHp, true);
        int pilihan = JOptionPane.showConfirmDialog(this, form, "Tambah dokter",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        Dokter d = new Dokter();
        d.setNama(nama.getText());
        d.setEmail(email.getText());
        d.setPoliId(daftarPoli.get(poli.getSelectedIndex()).getId());
        d.setProfesi(String.valueOf(profesi.getSelectedItem()));
        d.setNoStr(noStr.getText());
        d.setNoHp(noHp.getText());
        jalankan(() -> service.simpanDokter(d, username.getText(),
                new String(password.getPassword()), actor));
    }

    private void dialogUbah() {
        DokterView v = pilihan();
        if (v == null || !poliSiap()) return;

        JTextField nama = new JTextField(v.nama());
        JTextField username = new JTextField(v.username());
        JTextField email = new JTextField(email(v.email()));
        JPasswordField password = new JPasswordField();
        JComboBox<String> poli = new JComboBox<>(namaPoli());
        pilihPoli(poli, v.poliId());
        JComboBox<String> profesi = new JComboBox<>(PROFESI);
        profesi.setSelectedItem(v.profesi());
        JTextField noStr = new JTextField(v.noStr() == null ? "" : v.noStr());
        JTextField noHp = new JTextField(v.noHp() == null ? "" : v.noHp());

        JPanel form = formDokter(nama, username, email, password, poli, profesi, noStr, noHp, false);
        int pilihan = JOptionPane.showConfirmDialog(this, form, "Ubah data dokter",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        Dokter d = new Dokter();
        d.setId(v.id());
        d.setUserId(v.userId());
        d.setNama(nama.getText());
        d.setEmail(email.getText());
        d.setPoliId(daftarPoli.get(poli.getSelectedIndex()).getId());
        d.setProfesi(String.valueOf(profesi.getSelectedItem()));
        d.setNoStr(noStr.getText());
        d.setNoHp(noHp.getText());
        jalankan(() -> service.simpanDokter(d, username.getText(),
                new String(password.getPassword()), actor));
    }

    private JPanel formDokter(JTextField nama, JTextField username, JTextField email,
                              JPasswordField password, JComboBox<String> poli,
                              JComboBox<String> profesi, JTextField noStr, JTextField noHp,
                              boolean baru) {
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Nama lengkap")); form.add(nama);
        form.add(new JLabel("Username")); form.add(username);
        form.add(new JLabel("Email")); form.add(email);
        form.add(new JLabel("Password")); form.add(password);
        form.add(new JLabel("Poli layanan")); form.add(poli);
        form.add(new JLabel("Profesi")); form.add(profesi);
        form.add(new JLabel("No. STR")); form.add(noStr);
        form.add(new JLabel("No. HP")); form.add(noHp);
        form.add(new JLabel(""));
        form.add(new JLabel("<html><i>" + (baru
                ? "Email wajib diisi untuk akun baru."
                : "Kosongkan email jika tidak ingin mengubahnya; status verifikasi ikut direset bila email berubah.")
                + "<br>Password kosong saat ubah = tidak diganti.</i></html>"));
        return form;
    }

    private static String email(String nilai) {
        return nilai == null ? "" : nilai;
    }

    private boolean poliSiap() {
        if (daftarPoli.isEmpty()) {
            DialogUtil.error(this, "Data poli belum termuat. Tekan Segarkan lalu coba lagi.");
            return false;
        }
        return true;
    }

    private String[] namaPoli() {
        return daftarPoli.stream().map(Poli::getNama).toArray(String[]::new);
    }

    private void pilihPoli(JComboBox<String> combo, int poliId) {
        for (int i = 0; i < daftarPoli.size(); i++) {
            if (daftarPoli.get(i).getId() == poliId) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void aksiAktif() {
        DokterView d = pilihan();
        if (d == null) return;
        boolean baru = !d.active();
        if (!DialogUtil.konfirmasi(this, (baru ? "Aktifkan" : "Nonaktifkan") + " dokter ini?")) {
            return;
        }
        jalankan(() -> service.toggleActive("dokter", d.id(), baru, actor));
    }
}
