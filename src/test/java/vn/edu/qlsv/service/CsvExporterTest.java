package vn.edu.qlsv.service;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.edu.qlsv.model.*;
import vn.edu.qlsv.util.CsvExporter;
import static org.junit.jupiter.api.Assertions.*;

class CsvExporterTest {
    @TempDir Path folder;
    @Test void preservesVietnameseQuotesNewlinesAndNeutralizesFormulas() throws Exception {
        Path output = folder.resolve("lop.csv");
        CsvExporter.write(EntityType.CLASS, List.of(
            new DataRow(1, Map.of("ma_lop", "=1+1", "ten_lop", "Lớp \"Một\",\nTiếng Việt"))), output);
        assertEquals("\uFEFF\"Mã lớp\",\"Tên lớp\"\r\n\"'=1+1\",\"Lớp \"\"Một\"\",\nTiếng Việt\"\r\n", Files.readString(output));
    }
}
