import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Tạo mẫu Excel chuẩn OpenXML, không cần cài Excel hoặc thư viện bên ngoài. */
public class GenerateWorkbook {
    public static void main(String[] args) throws Exception {
        Path output = Path.of("docs/phan-cong-cong-viec.xlsx");
        Files.createDirectories(output.getParent());
        List<String[]> weeks = List.of(
            new String[]{"Tuần", "Công việc", "Sản phẩm cần có", "Người phụ trách", "Hạn", "Trạng thái", "Ghi chú"},
            new String[]{"1", "Phân tích yêu cầu, ERD, giao diện", "Đặc tả, mô hình dữ liệu, phác thảo", "", "", "Chưa cập nhật", "Điền theo thực tế nhóm"},
            new String[]{"2", "CSDL, kết nối, khung ứng dụng", "Schema, dữ liệu mẫu, cửa sổ chính", "", "", "Chưa cập nhật", ""},
            new String[]{"3", "CRUD lớp và sinh viên", "Thêm/xem/sửa/xóa, tìm kiếm, lọc lớp", "", "", "Chưa cập nhật", ""},
            new String[]{"4", "CRUD môn học và học kỳ", "Danh mục, quy tắc tín chỉ và năm học", "", "", "Chưa cập nhật", ""},
            new String[]{"5", "Kế hoạch học tập", "Bộ lọc, chống trùng, tổng tín chỉ", "", "", "Chưa cập nhật", ""},
            new String[]{"6", "Kiểm thử, báo cáo, đóng gói", "Kết quả test, ảnh, báo cáo và demo", "", "", "Chưa cập nhật", ""});
        List<String[]> assignments = new ArrayList<>();
        assignments.add(new String[]{"Mã", "Tuần", "Nội dung", "Phụ trách", "Người kiểm tra", "Bắt đầu", "Hạn", "Trạng thái", "Kết quả/Ghi chú"});
        String[] tasks = {"Chốt phạm vi và use case", "Thiết kế ERD và ràng buộc", "Thiết kế GUI và CSS",
            "Cài đặt kết nối và schema", "CRUD lớp", "CRUD sinh viên", "CRUD môn học", "CRUD học kỳ",
            "CRUD kế hoạch và bộ lọc", "Kiểm thử MySQL thực tế", "Hoàn thiện báo cáo và ảnh", "Đóng gói và luyện demo"};
        for (int i = 0; i < tasks.length; i++) assignments.add(new String[]{"CV" + String.format("%02d", i + 1), String.valueOf(i / 2 + 1), tasks[i], "", "", "", "", "Chưa cập nhật", ""});
        List<String[]> tests = new ArrayList<>();
        tests.add(new String[]{"Mã", "Tình huống", "Kết quả mong đợi", "Người kiểm tra", "Ngày", "Kết quả thực tế", "Đạt/Chưa đạt", "Ghi chú"});
        String[][] cases = {
            {"Kết nối đúng", "Mở tổng quan, tạo bảng còn thiếu"}, {"Sai mật khẩu", "Thông báo, cho nhập lại"},
            {"Tạo lớp và tạo mã trùng", "Lưu lớp; từ chối trùng"}, {"Thêm sinh viên tiếng Việt", "Lưu và đọc đúng"},
            {"Tìm không dấu, lọc lớp", "Kết quả đúng"}, {"Sửa thông tin sinh viên", "Lưu và tải lại đúng"},
            {"Ngày sinh/email/trường bắt buộc sai", "Chặn lưu và giải thích"}, {"Tín chỉ 0/1.5", "Chặn lưu"},
            {"Năm học hoặc ngày học kỳ sai", "Chặn lưu"}, {"Kế hoạch 2 môn 3+4 tín chỉ", "Tổng 7 khi lọc đúng sinh viên/kỳ"},
            {"Kế hoạch trùng", "Chặn lưu; giữ biểu mẫu"}, {"Sửa học kỳ kế hoạch", "Xuất hiện ở kỳ mới"},
            {"Xóa dữ liệu có liên kết", "Chặn xóa"}, {"Xóa hết tham chiếu rồi xóa gốc", "Xóa thành công"},
            {"Hủy xác nhận xóa", "Dữ liệu giữ nguyên"}, {"Mở lại ứng dụng", "Dữ liệu đã lưu vẫn còn"},
            {"Mất kết nối rồi phục hồi", "Báo lỗi; làm mới được sau phục hồi"}, {"Thu nhỏ cửa sổ", "Các nút/bộ lọc vẫn dùng được"}};
        for (int i = 0; i < cases.length; i++) tests.add(new String[]{"TC" + String.format("%02d", i + 1), cases[i][0], cases[i][1], "", "", "", "Chưa chạy", ""});
        List<List<String[]>> sheets = List.of(weeks, assignments, tests);
        String[] names = {"Ke hoach 6 tuan", "Phan cong", "Kiem thu"};
        String[] colors = {"6C7EE1", "92B9E3", "C688EB"};
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(output))) {
            StringBuilder types = new StringBuilder("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
            StringBuilder workbook = new StringBuilder("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");
            StringBuilder rels = new StringBuilder("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
            for (int i = 0; i < sheets.size(); i++) {
                int n = i + 1;
                types.append("<Override PartName=\"/xl/worksheets/sheet" + n + ".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
                workbook.append("<sheet name=\"" + names[i] + "\" sheetId=\"" + n + "\" r:id=\"rId" + n + "\"/>");
                rels.append("<Relationship Id=\"rId" + n + "\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet" + n + ".xml\"/>");
                put(zip, "xl/worksheets/sheet" + n + ".xml", sheet(sheets.get(i), colors[i]));
            }
            put(zip, "[Content_Types].xml", types.append("</Types>").toString());
            put(zip, "xl/workbook.xml", workbook.append("</sheets></workbook>").toString());
            put(zip, "xl/_rels/workbook.xml.rels", rels.append("<Relationship Id=\"rId4\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>").toString());
            put(zip, "_rels/.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            put(zip, "xl/styles.xml", """
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                <fonts count="2"><font><sz val="11"/><name val="Calibri"/><color rgb="FF26314C"/></font><font><b/><sz val="11"/><name val="Calibri"/><color rgb="FFFFFFFF"/></font></fonts>
                <fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF6C7EE1"/><bgColor indexed="64"/></patternFill></fill></fills>
                <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
                <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                <cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0" applyAlignment="1"><alignment vertical="top" wrapText="1"/></xf><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf></cellXfs>
                <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
                </styleSheet>
                """);
        }
        System.out.println("Created " + output.toAbsolutePath());
    }
    private static String sheet(List<String[]> rows, String color) {
        int columns = rows.getFirst().length;
        StringBuilder xml = new StringBuilder("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetPr><tabColor rgb=\"FF" + color + "\"/></sheetPr><dimension ref=\"A1:" + (char)('A' + columns - 1) + rows.size() + "\"/><sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews><cols>");
        for (int c = 1; c <= columns; c++) xml.append("<col min=\"" + c + "\" max=\"" + c + "\" width=\"" + (c == 1 ? 12 : c <= 3 ? 40 : 24) + "\" customWidth=\"1\"/>");
        xml.append("</cols><sheetData>");
        for (int i = 0; i < rows.size(); i++) {
            xml.append("<row r=\"" + (i + 1) + "\" ht=\"44\" customHeight=\"1\">");
            for (int c = 0; c < rows.get(i).length; c++) xml.append("<c r=\"" + (char)('A' + c) + (i + 1) + "\" t=\"inlineStr\" s=\"" + (i == 0 ? 1 : 0) + "\"><is><t xml:space=\"preserve\">" + escape(rows.get(i)[c]) + "</t></is></c>");
            xml.append("</row>");
        }
        return xml.append("</sheetData><autoFilter ref=\"A1:" + (char)('A' + columns - 1) + rows.size() + "\"/></worksheet>").toString();
    }
    private static String escape(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    private static void put(ZipOutputStream zip, String name, String xml) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" + xml).getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
