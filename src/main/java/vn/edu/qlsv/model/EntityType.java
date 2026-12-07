package vn.edu.qlsv.model;

import java.util.List;
import static vn.edu.qlsv.model.Field.*;

/** Danh sách cố định: tên bảng/cột không lấy từ đầu vào người dùng. */
public enum EntityType {
    CLASS("lop", "Lớp học", "Quản lý danh sách lớp và tổ chức sinh viên.", "ma_lop", "ten_lop",
        List.of(text("ma_lop", "Mã lớp", true, 30), text("ten_lop", "Tên lớp", true, 120))),
    STUDENT("sinh_vien", "Sinh viên", "Thông tin sinh viên, lớp học và liên hệ.", "ma_sinh_vien", "ho_ten",
        List.of(text("ma_sinh_vien", "Mã sinh viên", true, 30), text("ho_ten", "Họ và tên", true, 120),
            date("ngay_sinh", "Ngày sinh", true),
            new Field("gioi_tinh", "Giới tính", Kind.CHOICE, true, 10, null),
            text("email", "Thư điện tử", false, 160), text("so_dien_thoai", "Số điện thoại", false, 20),
            text("dia_chi", "Địa chỉ", false, 255), ref("lop_id", "Lớp", CLASS))),
    COURSE("mon_hoc", "Môn học", "Danh mục môn học và số tín chỉ.", "ma_mon", "ten_mon",
        List.of(text("ma_mon", "Mã môn", true, 30), text("ten_mon", "Tên môn", true, 160),
            number("so_tin_chi", "Số tín chỉ"), text("mo_ta", "Mô tả", false, 500))),
    SEMESTER("hoc_ky", "Học kỳ", "Tổ chức học kỳ theo từng năm học.", "ten_hoc_ky", "nam_bat_dau",
        List.of(text("ten_hoc_ky", "Tên học kỳ", true, 60), number("nam_bat_dau", "Năm bắt đầu"),
            number("nam_ket_thuc", "Năm kết thúc"), date("ngay_bat_dau", "Ngày bắt đầu", true),
            date("ngay_ket_thuc", "Ngày kết thúc", true))),
    PLAN("ke_hoach_hoc_tap", "Kế hoạch học tập", "Các môn sinh viên cần học trong từng học kỳ.", "id", "id",
        List.of(ref("sinh_vien_id", "Sinh viên", STUDENT), ref("mon_hoc_id", "Môn học", COURSE),
            ref("hoc_ky_id", "Học kỳ", SEMESTER), text("ghi_chu", "Ghi chú", false, 500)));

    public final String table;
    public final String title;
    public final String description;
    public final String code;
    public final String name;
    public final List<Field> fields;

    EntityType(String table, String title, String description, String code, String name, List<Field> fields) {
        this.table = table; this.title = title; this.description = description;
        this.code = code; this.name = name; this.fields = fields;
    }

    public String label(DataRow row) {
        if (this == SEMESTER) return row.text("ten_hoc_ky") + " · " + row.text("nam_bat_dau") + "–" + row.text("nam_ket_thuc");
        return row.text(code) + " · " + row.text(name);
    }
}
