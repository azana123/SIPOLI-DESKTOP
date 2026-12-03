package sipoli.ui.common;

import javax.swing.table.DefaultTableModel;
import java.util.Collection;
import java.util.function.Function;

/** Pembuat DefaultTableModel dari DTO, supaya panel tidak mengulang boilerplate. */
public final class TableModelUtil {
    private TableModelUtil() { }

    public static <T> DefaultTableModel model(
            String[] kolom, Collection<T> data, Function<T, Object[]> mapper) {
        DefaultTableModel model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (T item : data) {
            model.addRow(mapper.apply(item));
        }
        return model;
    }
}
