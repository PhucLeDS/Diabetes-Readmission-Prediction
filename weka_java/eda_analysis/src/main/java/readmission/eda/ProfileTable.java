package readmission.eda;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import readmission.shared.CsvTable;

/** Adds typed profile values to the CSV schema used by the exporters. */
final class ProfileTable {
    private final List<String> columns;
    private final List<List<String>> rows = new ArrayList<>();

    ProfileTable(String... columns) {
        this.columns = List.of(columns);
    }

    void add(Object... values) {
        rows.add(Arrays.stream(values).map(ProfileTable::text).toList());
    }

    CsvTable csv() {
        return new CsvTable(columns, rows);
    }

    private static String text(Object value) {
        if (value == null || value instanceof Double number && Double.isNaN(number)) {
            return "";
        }
        if (value instanceof Boolean flag) {
            return flag ? "True" : "False";
        }
        return value.toString();
    }
}
