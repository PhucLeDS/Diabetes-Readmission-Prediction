package readmission.eda;

import java.util.List;
import readmission.shared.CsvTable;

/** Provides named access to the cells of an evidence table. */
final class TableRows {
    private TableRows() {}

    static List<Row> of(CsvTable table) {
        return table.rows().stream().map(row -> new Row(table, row)).toList();
    }

    record Row(CsvTable schema, List<String> cells) {
        String text(String column) {
            return cells.get(schema.column(column));
        }

        int count(String column) {
            return Integer.parseInt(text(column));
        }

        double number(String column) {
            String value = text(column);
            return value.isEmpty() ? Double.NaN : Double.parseDouble(value);
        }

        boolean matches(String column, String value) {
            return text(column).equals(value);
        }
    }
}
