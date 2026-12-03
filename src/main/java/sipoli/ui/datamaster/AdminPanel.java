package sipoli.ui.datamaster;

import sipoli.model.Actor;
import sipoli.model.Admin;
import sipoli.model.AdminView;
import sipoli.service.DatamasterService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Data admin. Pembuatan akun divalidasi terhadap data civitas dan hanya oleh Super Admin. */
public class AdminPanel extends JPanel {
    private final DatamasterService service = new DatamasterService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<AdminView> data = new ArrayList<>();
    private final JButton tambah = new JButton("Tambah admin");
    private final JButton ubah = new JButton("Ubah data");
    private final JButton aktif = new JButton("Aktif / nonaktif");

    public AdminPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        tambah.setEnabled(false);
        ubah.setEnabled(false);
        aktif.setEnabled(false);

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
                    aktif.setEnabled(boleh);
                },
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void muat() {
        new UiTask<>(service::daftarAdmin, this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<AdminView> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "Nama", "Username", "NIM/NIP", "Email", "Verifikasi",
                        "Super admin", "HP", "Aktif"},
                data,
                a -> new Object[]{a.id(), a.nama(), a.username(), a.nimNip(), email(a.email()),
                        a.emailVerified() ? "Terverifikasi" : "Belum", a.superAdmin(),
                        a.noHp(), a.active()}));
    }

    private AdminView pilihan() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris admin terlebih dahulu.");
            return null;
        }
        return data.get(tabel.convertRowIndexToModel(baris));
    }

    private void dialogTambah() {
        JTextField nimNip = new JTextField();
        JTextField username = new JTextField();
        JTextField email = new JTextField();
        JPasswordField password = new JPasswordField();
        JTextField noHp = new JTextField();
        JCheckBox superAdmin = new JCheckBox("Super Admin");

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("NIM/NIP civitas")); form.add(nimNip);
        form.add(new JLabel("Username")); form.add(username);
        form.add(new JLabel("Email")); form.add(email);
        form.add(new JLabel("Password")); form.add(password);
        form.add(new JLabel("No. HP")); form.add(noHp);
        form.add(new JLabel("Peran")); form.add(superAdmin);
        form.add(new JLabel(""));
        form.add(new JLabel("<html><i>Nama admin diambil dari data civitas."
                + "<br>Email wajib diisi untuk akun baru.</i></html>"));

        int pilihan = JOptionPane.showConfirmDialog(this, form, "Tambah admin",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        Admin a = new Admin();
        a.setNimNip(nimNip.getText());
        a.setEmail(email.getText());
        a.setNoHp(noHp.getText());
        a.setSuperAdmin(superAdmin.isSelected());
        jalankan(() -> service.simpanAdmin(a, username.getText(),
                new String(password.getPassword()), actor));
    }

    private void dialogUbah() {
        AdminView v = pilihan();
        if (v == null) return;

        JTextField username = new JTextField(v.username());
        JTextField email = new JTextField(email(v.email()));
        JPasswordField password = new JPasswordField();
        JTextField noHp = new JTextField(v.noHp() == null ? "" : v.noHp());
        JCheckBox superAdmin = new JCheckBox("Super Admin", v.superAdmin());

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Nama")); form.add(new JLabel(v.nama()));
        form.add(new JLabel("NIM/NIP")); form.add(new JLabel(v.nimNip()));
        form.add(new JLabel("Username")); form.add(username);
        form.add(new JLabel("Email")); form.add(email);
        form.add(new JLabel("Password baru")); form.add(password);
        form.add(new JLabel("No. HP")); form.add(noHp);
        form.add(new JLabel("Peran")); form.add(superAdmin);
        form.add(new JLabel(""));
        form.add(new JLabel("<html><i>Password kosong = tidak diganti."
                + "<br>Kosongkan email jika tidak ingin mengubahnya; status verifikasi ikut direset bila email berubah.</i></html>"));

        int pilihan = JOptionPane.showConfirmDialog(this, form, "Ubah data admin",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        Admin a = new Admin();
        a.setId(v.id());
        a.setUserId(v.userId());
        a.setNama(v.nama());
        a.setNimNip(v.nimNip());
        a.setEmail(email.getText());
        a.setNoHp(noHp.getText());
        a.setSuperAdmin(superAdmin.isSelected());
        jalankan(() -> service.simpanAdmin(a, username.getText(),
                new String(password.getPassword()), actor));
    }

    private static String email(String nilai) {
        return nilai == null ? "" : nilai;
    }

    private void aksiAktif() {
        AdminView a = pilihan();
        if (a == null) return;
        boolean baru = !a.active();
        if (!DialogUtil.konfirmasi(this, (baru ? "Aktifkan" : "Nonaktifkan") + " admin ini?")) {
            return;
        }
        jalankan(() -> service.toggleActive("admin", a.id(), baru, actor));
    }
}
