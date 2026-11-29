package readmission.shared;

import java.util.List;

/** Provides named access to the cells of an evidence table. */
public final class TableRows {
    private TableRows() {}

    public static List<Row> of(CsvTable table) {
        return table.rows().stream().map(row -> new Row(table, row)).toList();
    }

    public record Row(CsvTable schema, List<String> cells) {
        public String text(String column) {
            return cells.get(schema.column(column));
        }

        public int count(String column) {
            return Integer.parseInt(text(column));
        }

        public double number(String column) {
            String value = text(column);
            return value.isEmpty() ? Double.NaN : Double.parseDouble(value);
        }

        public boolean matches(String column, String value) {
            return text(column).equals(value);
        }
    }
}
