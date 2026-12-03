package sipoli.ui;

import sipoli.model.Actor;
import sipoli.model.ReservasiView;
import sipoli.service.DashboardService;
import sipoli.service.ReservasiService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Check-in, reschedule, dan pembatalan reservasi. */
public class ReservasiPanel extends JPanel {
    private final ReservasiService service = new ReservasiService();
    private final DashboardService dashboard = new DashboardService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<ReservasiView> data = new ArrayList<>();

    public ReservasiPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        JButton checkin = new JButton("Check-in");
        JButton reschedule = new JButton("Reschedule");
        JButton batal = new JButton("Batalkan");

        JPanel tombol = new JPanel();
        tombol.add(segarkan);
        tombol.add(checkin);
        tombol.add(reschedule);
        tombol.add(batal);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> muat());
        checkin.addActionListener(e -> {
            long id = idTerpilih();
            if (id >= 0 && DialogUtil.konfirmasi(this, "Check-in pasien ini?")) {
                jalankan(() -> service.checkin(id, actor));
            }
        });
        reschedule.addActionListener(e -> {
            long id = idTerpilih();
            if (id < 0) return;
            Integer jadwalBaru = DialogUtil.inputAngka(this, "ID jadwal baru (poli harus sama):");
            if (jadwalBaru != null) {
                jalankan(() -> service.reschedule(id, jadwalBaru, actor));
            }
        });
        batal.addActionListener(e -> {
            long id = idTerpilih();
            if (id < 0) return;
            String alasan = DialogUtil.input(this, "Alasan batal: pasien / tidak_konfirmasi / jadwal_ditutup / admin");
            if (alasan != null && !alasan.isBlank()) {
                jalankan(() -> service.batal(id, alasan.trim(), actor));
            }
        });
        muat();
    }

    @FunctionalInterface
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
        new UiTask<>(() -> dashboard.muat().reservasiHariIniList(),
                this::tampilkan, e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<ReservasiView> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "No. Reservasi", "Pasien", "Poli", "Jam", "Status"},
                data,
                r -> new Object[]{r.id(), r.noReservasi(), r.pasien(), r.poli(), r.jamMulai(), r.status()}));
    }

    private long idTerpilih() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris reservasi terlebih dahulu.");
            return -1;
        }
        return (Long) tabel.getValueAt(baris, 0);
    }
}
