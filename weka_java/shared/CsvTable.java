package shared;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;

/** A CSV table whose fields retain their original text, including empty strings. */
public record CsvTable(List<String> columns, List<List<String>> rows) {
    private static final CSVFormat CSV = CSVFormat.RFC4180.builder()
            .setRecordSeparator("\n")
            .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW)
            .get();

    public CsvTable {
        columns = List.copyOf(columns);
        if (columns.isEmpty() || columns.stream().anyMatch(String::isBlank)
                || new HashSet<>(columns).size() != columns.size()) {
            throw new IllegalArgumentException("CSV headers must be nonblank and unique.");
        }
        var checkedRows = new ArrayList<List<String>>(rows.size());
        for (List<String> row : rows) {
            if (row.size() != columns.size()) {
                throw new IllegalArgumentException("CSV record " + (checkedRows.size() + 2)
                        + " has " + row.size() + " fields, expected " + columns.size() + ".");
            }
            checkedRows.add(List.copyOf(row));
        }
        rows = List.copyOf(checkedRows);
    }

    public static CsvTable read(Path path) throws IOException {
        return parse(InputFiles.text(Files.readAllBytes(path)), path.toString());
    }

    public void write(Path path) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        Files.writeString(path, toCsv(), StandardCharsets.UTF_8);
    }

    public static CsvTable parse(String text, String source) throws IOException {
        try (var parser = CSV.builder().setHeader().get().parse(new java.io.StringReader(text))) {
            var rows = new ArrayList<List<String>>();
            for (CSVRecord record : parser) {
                rows.add(record.toList());
            }
            return new CsvTable(parser.getHeaderNames(), rows);
        } catch (IllegalArgumentException | UncheckedIOException error) {
            throw new IOException(source + ": " + error.getMessage(), error);
        }
    }

    public int column(String name) {
        int index = columns.indexOf(name);
        if (index < 0) {
            throw new IllegalArgumentException("Missing CSV column: " + name);
        }
        return index;
    }

    public String toCsv() throws IOException {
        var output = new StringWriter();
        try (var printer = CSV.print(output)) {
            printer.printRecord(columns);
            for (var row : rows) {
                printer.printRecord(row);
            }
        }
        return output.toString();
    }
}
