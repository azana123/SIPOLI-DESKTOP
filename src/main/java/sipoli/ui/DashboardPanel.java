package sipoli.ui;

import sipoli.model.DashboardSummary;
import sipoli.model.ReservasiView;
import sipoli.service.DashboardService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Ringkasan hari ini: angka + tabel reservasi. */
public class DashboardPanel extends JPanel {
    private final DashboardService service = new DashboardService();
    private final JLabel statistik = new JLabel("Memuat…");
    private final JTable tabel = new JTable();
    private final JButton segarkan = new JButton("Segarkan");

    public DashboardPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel atas = new JPanel(new BorderLayout());
        atas.add(statistik, BorderLayout.WEST);
        atas.add(segarkan, BorderLayout.EAST);
        add(atas, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> muat());
        muat();
    }

    private void muat() {
        segarkan.setEnabled(false);
        new UiTask<>(service::muat, this::tampilkan, e -> {
            segarkan.setEnabled(true);
            statistik.setText("Gagal memuat data");
            DialogUtil.error(this, e.getMessage());
        }).execute();
    }

    private void tampilkan(DashboardSummary ringkasan) {
        statistik.setText(String.format(
                "Reservasi hari ini: %d   |   Menunggu konfirmasi: %d   |   Resep menunggu: %d",
                ringkasan.reservasiHariIni(), ringkasan.menungguKonfirmasi(),
                ringkasan.resepMenunggu()));
        List<ReservasiView> data = ringkasan.reservasiHariIniList();
        tabel.setModel(TableModelUtil.model(
                new String[]{"No. Reservasi", "Pasien", "Poli", "Jam", "Status"},
                data,
                r -> new Object[]{r.noReservasi(), r.pasien(), r.poli(), r.jamMulai(), r.status()}));
        segarkan.setEnabled(true);
    }
}
