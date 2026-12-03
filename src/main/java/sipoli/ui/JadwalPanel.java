package sipoli.ui;

import sipoli.model.Actor;
import sipoli.model.DokterView;
import sipoli.model.Jadwal;
import sipoli.model.JadwalView;
import sipoli.model.Poli;
import sipoli.service.DatamasterService;
import sipoli.service.JadwalService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Kelola jadwal: daftar, tambah, ubah, dan tutup jadwal. */
public class JadwalPanel extends JPanel {
    private static final String TANPA_DOKTER = "— tanpa dokter —";

    private final JadwalService service = new JadwalService();
    private final DatamasterService master = new DatamasterService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<JadwalView> data = new ArrayList<>();
    private final List<Poli> daftarPoli = new ArrayList<>();
    private final List<DokterView> daftarDokter = new ArrayList<>();

    public JadwalPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        JButton tambah = new JButton("Tambah jadwal");
        JButton ubah = new JButton("Ubah jadwal");
        JButton tutup = new JButton("Tutup jadwal");

        JPanel tombol = new JPanel();
        tombol.add(segarkan);
        tombol.add(tambah);
        tombol.add(ubah);
        tombol.add(tutup);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> {
            muatMaster();
            muat();
        });
        tambah.addActionListener(e -> dialogJadwal(null));
        ubah.addActionListener(e -> {
            JadwalView j = pilihan();
            if (j != null) {
                dialogJadwal(j);
            }
        });
        tutup.addActionListener(e -> aksiTutup());
        muatMaster();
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

    private record Master(List<Poli> poli, List<DokterView> dokter) { }

    private void muatMaster() {
        new UiTask<>(() -> new Master(master.daftarPoli(), master.daftarDokterAktif()),
                hasil -> {
                    daftarPoli.clear();
                    daftarPoli.addAll(hasil.poli());
                    daftarDokter.clear();
                    daftarDokter.addAll(hasil.dokter());
                },
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<JadwalView> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "Poli", "Dokter", "Tanggal", "Mulai", "Selesai", "Kuota",
                        "Terpakai", "Status efektif", "Publikasi"},
                data,
                j -> new Object[]{j.id(), j.poli(), j.dokter(), j.tanggal(), j.jamMulai(),
                        j.jamSelesai(), j.kuota(), j.terpakai(), statusTeks(j.statusEfektif()),
                        j.dipublikasi()}));
    }

    private JadwalView pilihan() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris jadwal terlebih dahulu.");
            return null;
        }
        return data.get(tabel.convertRowIndexToModel(baris));
    }

    private void aksiTutup() {
        JadwalView j = pilihan();
        if (j == null) return;
        if ("selesai".equals(j.statusEfektif())) {
            DialogUtil.info(this, "Jadwal ini sudah selesai karena waktu layanannya telah berakhir.");
            return;
        }
        if ("tutup".equals(j.statusEfektif())) {
            DialogUtil.info(this, "Jadwal ini sudah berstatus tutup.");
            return;
        }
        if (!DialogUtil.konfirmasi(this,
                "Tutup jadwal ini? Reservasi aktif akan dibatalkan otomatis.")) {
            return;
        }
        jalankan(() -> service.tutup(j.id(), actor));
    }

    private void dialogJadwal(JadwalView existing) {
        if (daftarPoli.isEmpty()) {
            DialogUtil.error(this, "Data poli belum termuat. Tekan Segarkan lalu coba lagi.");
            return;
        }

        JComboBox<String> poliCombo = new JComboBox<>(
                daftarPoli.stream().map(Poli::getNama).toArray(String[]::new));
        JComboBox<String> dokterCombo = new JComboBox<>();
        List<DokterView> dokterPilihan = new ArrayList<>();

        Runnable isiDokter = () -> {
            dokterCombo.removeAllItems();
            dokterPilihan.clear();
            dokterCombo.addItem(TANPA_DOKTER);
            int indeks = poliCombo.getSelectedIndex();
            if (indeks < 0) {
                return;
            }
            int poliId = daftarPoli.get(indeks).getId();
            for (DokterView d : daftarDokter) {
                if (d.poliId() == poliId) {
                    dokterPilihan.add(d);
                    dokterCombo.addItem(d.nama());
                }
            }
        };

        if (existing != null) {
            pilihPoli(poliCombo, existing.poliId());
        }
        isiDokter.run();
        if (existing != null && existing.dokterId() != null) {
            pilihDokter(dokterCombo, dokterPilihan, existing.dokterId());
        }
        poliCombo.addActionListener(e -> isiDokter.run());

        JTextField tanggal = new JTextField(existing == null
                ? LocalDate.now().plusDays(1).toString() : existing.tanggal().toString());
        JTextField mulai = new JTextField(existing == null
                ? "08:00" : existing.jamMulai().toString());
        JTextField selesai = new JTextField(existing == null
                ? "16:00" : existing.jamSelesai().toString());
        JTextField kuota = new JTextField(existing == null || existing.kuota() == null
                ? "" : String.valueOf(existing.kuota()));
        JCheckBox publikasi = new JCheckBox("Publikasikan", existing != null && existing.dipublikasi());

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Poli")); form.add(poliCombo);
        form.add(new JLabel("Dokter")); form.add(dokterCombo);
        form.add(new JLabel("Tanggal (YYYY-MM-DD)")); form.add(tanggal);
        form.add(new JLabel("Jam mulai (HH:MM)")); form.add(mulai);
        form.add(new JLabel("Jam selesai (HH:MM)")); form.add(selesai);
        form.add(new JLabel("Kuota (kosong = ikut poli)")); form.add(kuota);
        form.add(new JLabel("Status")); form.add(publikasi);

        int pilihan = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Tambah jadwal" : "Ubah jadwal",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            LocalDate tgl = LocalDate.parse(tanggal.getText().trim());
            LocalTime jamMulai = LocalTime.parse(mulai.getText().trim());
            LocalTime jamSelesai = LocalTime.parse(selesai.getText().trim());
            if (!jamSelesai.isAfter(jamMulai)) {
                DialogUtil.error(this, "Jam selesai harus setelah jam mulai.");
                return;
            }
            Integer nilaiKuota = kuota.getText().isBlank()
                    ? null : Integer.valueOf(kuota.getText().trim());
            if (nilaiKuota != null && nilaiKuota <= 0) {
                DialogUtil.error(this, "Kuota harus lebih dari 0 atau dikosongkan.");
                return;
            }

            int indeksPoli = poliCombo.getSelectedIndex();
            int indeksDokter = dokterCombo.getSelectedIndex();
            Jadwal j = new Jadwal();
            if (existing != null) {
                j.setId(existing.id());
            }
            j.setPoliId(daftarPoli.get(indeksPoli).getId());
            j.setDokterId(indeksDokter <= 0 ? null : dokterPilihan.get(indeksDokter - 1).id());
            j.setTanggal(tgl);
            j.setJamMulai(jamMulai);
            j.setJamSelesai(jamSelesai);
            j.setKuota(nilaiKuota);
            j.setStatus(existing == null ? "buka" : existing.status());
            j.setDipublikasi(publikasi.isSelected());

            jalankan(() -> {
                if (existing == null) {
                    service.tambah(j, actor);
                } else {
                    service.ubah(j, actor);
                }
            });
        } catch (DateTimeParseException | NumberFormatException e) {
            DialogUtil.error(this, "Periksa kembali format tanggal, jam, dan kuota.");
        }
    }

    private static String statusTeks(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case "buka" -> "Buka";
            case "penuh" -> "Penuh";
            case "tutup" -> "Tutup";
            case "selesai" -> "Selesai";
            default -> status;
        };
    }

    private void pilihPoli(JComboBox<String> combo, int poliId) {
        for (int i = 0; i < daftarPoli.size(); i++) {
            if (daftarPoli.get(i).getId() == poliId) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void pilihDokter(JComboBox<String> combo, List<DokterView> pilihan, long dokterId) {
        for (int i = 0; i < pilihan.size(); i++) {
            if (pilihan.get(i).id() == dokterId) {
                combo.setSelectedIndex(i + 1);
                return;
            }
        }
    }
}
