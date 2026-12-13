package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.exception.ApiException;
import org.dhatim.fastexcel.reader.Cell;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Reads email addresses from the first sheet of an .xlsx file or from a .csv file. With a heading such as "Email" in the
 * first row that column is used, otherwise every cell that contains an @.
 */
final class EmailList {

    private EmailList() {
    }

    static List<String> read(byte[] content) {
        List<List<String>> rows;
        if (content.length > 1 && content[0] == 'P' && content[1] == 'K') {
            rows = excel(content);
        } else if (new String(content, StandardCharsets.ISO_8859_1).chars().anyMatch(c -> c == 0)) {
            throw ApiException.badRequest("UNSUPPORTED_FILE_TYPE", "Only .xlsx and .csv files are allowed. Save old .xls files as .xlsx");
        } else {
            rows = new String(content, StandardCharsets.UTF_8).replace("\uFEFF", "").lines()
                    .map(line -> Stream.of(line.split("[,;\t]")).map(v -> v.replace("\"", "").strip()).toList()).toList();
        }
        return emails(rows);
    }

    private static List<List<String>> excel(byte[] content) {
        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(content));
             Stream<Row> rows = workbook.getFirstSheet().openStream()) {
            return rows.map(row -> {
                List<String> values = new ArrayList<>();
                for (int i = 0; i < row.getCellCount(); i++) {
                    Cell cell = row.getCell(i);
                    values.add(cell == null || cell.getText() == null ? "" : cell.getText().strip());
                }
                return values;
            }).toList();
        } catch (Exception e) {
            throw ApiException.badRequest("UPLOAD_FAILED", "The Excel file could not be read");
        }
    }

    private static List<String> emails(List<List<String>> rows) {
        int column = -1;
        if (!rows.isEmpty()) {
            List<String> heading = rows.get(0);
            for (int i = 0; i < heading.size() && column < 0; i++) {
                if (!heading.get(i).contains("@") && heading.get(i).toLowerCase().matches(".*e-?mail.*")) {
                    column = i;
                }
            }
        }
        List<String> found = new ArrayList<>();
        for (List<String> row : column < 0 ? rows : rows.subList(1, rows.size())) {
            if (column < 0) {
                row.stream().filter(v -> v.contains("@")).forEach(found::add);
            } else if (column < row.size() && !row.get(column).isBlank()) {
                found.add(row.get(column));
            }
        }
        return found;
    }
}
