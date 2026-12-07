-- Dữ liệu minh họa giả lập, chỉ thêm khi chạy thủ công; không ghi đè dữ liệu có sẵn.
-- Mở MySQL CLI với --default-character-set=utf8mb4 rồi chạy SOURCE theo hướng dẫn.
USE quan_ly_sinh_vien;
SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO lop(ma_lop,ten_lop)
SELECT 'DEMO-CNTT01','Công nghệ thông tin 01' WHERE NOT EXISTS (SELECT 1 FROM lop WHERE ma_lop='DEMO-CNTT01');
INSERT INTO lop(ma_lop,ten_lop)
SELECT 'DEMO-CNTT02','Công nghệ thông tin 02' WHERE NOT EXISTS (SELECT 1 FROM lop WHERE ma_lop='DEMO-CNTT02');

INSERT INTO sinh_vien(ma_sinh_vien,ho_ten,ngay_sinh,gioi_tinh,email,lop_id)
SELECT 'DEMO-SV001','Nguyễn Minh An','2005-09-25','Nam','an@example.com',id FROM lop
WHERE ma_lop='DEMO-CNTT01' AND NOT EXISTS (SELECT 1 FROM sinh_vien WHERE ma_sinh_vien='DEMO-SV001');
INSERT INTO sinh_vien(ma_sinh_vien,ho_ten,ngay_sinh,gioi_tinh,email,lop_id)
SELECT 'DEMO-SV002','Trần Ngọc Linh','2005-03-12','Nữ','linh@example.com',id FROM lop
WHERE ma_lop='DEMO-CNTT01' AND NOT EXISTS (SELECT 1 FROM sinh_vien WHERE ma_sinh_vien='DEMO-SV002');
INSERT INTO sinh_vien(ma_sinh_vien,ho_ten,ngay_sinh,gioi_tinh,email,lop_id)
SELECT 'DEMO-SV003','Lê Hoàng Nam','2004-11-08','Nam','nam@example.com',id FROM lop
WHERE ma_lop='DEMO-CNTT02' AND NOT EXISTS (SELECT 1 FROM sinh_vien WHERE ma_sinh_vien='DEMO-SV003');
INSERT INTO sinh_vien(ma_sinh_vien,ho_ten,ngay_sinh,gioi_tinh,email,lop_id)
SELECT 'DEMO-SV004','Phạm Thu Hà','2005-07-19','Nữ','ha@example.com',id FROM lop
WHERE ma_lop='DEMO-CNTT02' AND NOT EXISTS (SELECT 1 FROM sinh_vien WHERE ma_sinh_vien='DEMO-SV004');
INSERT INTO sinh_vien(ma_sinh_vien,ho_ten,ngay_sinh,gioi_tinh,email,lop_id)
SELECT 'DEMO-SV005','Đặng Gia Bảo','2005-01-30','Nam','bao@example.com',id FROM lop
WHERE ma_lop='DEMO-CNTT01' AND NOT EXISTS (SELECT 1 FROM sinh_vien WHERE ma_sinh_vien='DEMO-SV005');

INSERT INTO mon_hoc(ma_mon,ten_mon,so_tin_chi,mo_ta)
SELECT 'DEMO-JAVA','Lập trình Java',3,'Lập trình hướng đối tượng với Java'
WHERE NOT EXISTS (SELECT 1 FROM mon_hoc WHERE ma_mon='DEMO-JAVA');
INSERT INTO mon_hoc(ma_mon,ten_mon,so_tin_chi,mo_ta)
SELECT 'DEMO-CSDL','Cơ sở dữ liệu',3,'Mô hình quan hệ và truy vấn SQL'
WHERE NOT EXISTS (SELECT 1 FROM mon_hoc WHERE ma_mon='DEMO-CSDL');
INSERT INTO mon_hoc(ma_mon,ten_mon,so_tin_chi,mo_ta)
SELECT 'DEMO-CTDL','Cấu trúc dữ liệu',4,'Cấu trúc dữ liệu và giải thuật'
WHERE NOT EXISTS (SELECT 1 FROM mon_hoc WHERE ma_mon='DEMO-CTDL');
INSERT INTO mon_hoc(ma_mon,ten_mon,so_tin_chi,mo_ta)
SELECT 'DEMO-MMT','Mạng máy tính',3,'Kiến thức nền tảng về mạng'
WHERE NOT EXISTS (SELECT 1 FROM mon_hoc WHERE ma_mon='DEMO-MMT');

INSERT INTO hoc_ky(ten_hoc_ky,nam_bat_dau,nam_ket_thuc,ngay_bat_dau,ngay_ket_thuc)
SELECT 'Học kỳ 1',2026,2027,'2026-09-01','2027-01-15'
WHERE NOT EXISTS (SELECT 1 FROM hoc_ky WHERE ten_hoc_ky='Học kỳ 1' AND nam_bat_dau=2026 AND nam_ket_thuc=2027);
INSERT INTO hoc_ky(ten_hoc_ky,nam_bat_dau,nam_ket_thuc,ngay_bat_dau,ngay_ket_thuc)
SELECT 'Học kỳ 2',2026,2027,'2027-02-01','2027-06-15'
WHERE NOT EXISTS (SELECT 1 FROM hoc_ky WHERE ten_hoc_ky='Học kỳ 2' AND nam_bat_dau=2026 AND nam_ket_thuc=2027);

INSERT INTO ke_hoach_hoc_tap(sinh_vien_id,mon_hoc_id,hoc_ky_id,ghi_chu)
SELECT s.id,m.id,h.id,'Dữ liệu minh họa'
FROM sinh_vien s CROSS JOIN mon_hoc m CROSS JOIN hoc_ky h
WHERE s.ma_sinh_vien IN ('DEMO-SV001','DEMO-SV002','DEMO-SV003','DEMO-SV004','DEMO-SV005')
AND m.ma_mon IN ('DEMO-JAVA','DEMO-CSDL')
AND h.ten_hoc_ky='Học kỳ 1' AND h.nam_bat_dau=2026 AND h.nam_ket_thuc=2027
AND NOT EXISTS (SELECT 1 FROM ke_hoach_hoc_tap k WHERE k.sinh_vien_id=s.id AND k.mon_hoc_id=m.id AND k.hoc_ky_id=h.id);

INSERT INTO ke_hoach_hoc_tap(sinh_vien_id,mon_hoc_id,hoc_ky_id,ghi_chu)
SELECT s.id,m.id,h.id,'Kế hoạch học kỳ 2 - dữ liệu minh họa'
FROM sinh_vien s CROSS JOIN mon_hoc m CROSS JOIN hoc_ky h
WHERE s.ma_sinh_vien IN ('DEMO-SV001','DEMO-SV002','DEMO-SV003','DEMO-SV004','DEMO-SV005')
AND m.ma_mon IN ('DEMO-CTDL','DEMO-MMT')
AND h.ten_hoc_ky='Học kỳ 2' AND h.nam_bat_dau=2026 AND h.nam_ket_thuc=2027
AND NOT EXISTS (SELECT 1 FROM ke_hoach_hoc_tap k WHERE k.sinh_vien_id=s.id AND k.mon_hoc_id=m.id AND k.hoc_ky_id=h.id);
COMMIT;
