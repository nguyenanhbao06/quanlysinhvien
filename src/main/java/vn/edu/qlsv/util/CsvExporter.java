package vn.edu.qlsv.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import vn.edu.qlsv.model.*;

/** CSV UTF-8 có BOM, giữ tiếng Việt và vô hiệu hóa công thức từ nội dung ô. */
public final class CsvExporter {
    private CsvExporter() { }
    public static void write(EntityType type, List<DataRow> rows, Path file) throws IOException {
        List<String> headers = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        for (Field field : type.fields) {
            headers.add(field.label());
            keys.add(field.name() + (field.kind() == Field.Kind.REFERENCE ? "_label" : ""));
        }
        if (type == EntityType.PLAN) { headers.add("Số tín chỉ"); keys.add("so_tin_chi"); }
        try (var writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writer.write(line(headers));
            for (DataRow row : rows) writer.write(line(keys.stream().map(row::text).toList()));
        }
    }
    private static String line(List<String> cells) {
        return cells.stream().map(CsvExporter::cell).collect(java.util.stream.Collectors.joining(",")) + "\r\n";
    }
    private static String cell(String value) {
        String stripped = value.stripLeading();
        if ((!stripped.isEmpty() && "=+-@".indexOf(stripped.charAt(0)) >= 0)
                || (!value.isEmpty() && "\t\r\n".indexOf(value.charAt(0)) >= 0)) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
