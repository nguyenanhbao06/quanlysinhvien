CREATE TABLE IF NOT EXISTS lop (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 ma_lop VARCHAR(30) NOT NULL UNIQUE,
 ten_lop VARCHAR(120) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sinh_vien (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 ma_sinh_vien VARCHAR(30) NOT NULL UNIQUE,
 ho_ten VARCHAR(120) NOT NULL,
 ngay_sinh DATE NOT NULL,
 gioi_tinh VARCHAR(10) NOT NULL,
 email VARCHAR(160),
 so_dien_thoai VARCHAR(20),
 dia_chi VARCHAR(255),
 lop_id BIGINT NOT NULL,
 CONSTRAINT fk_sv_lop FOREIGN KEY (lop_id) REFERENCES lop(id) ON DELETE RESTRICT,
 CONSTRAINT ck_sv_gioi_tinh CHECK (gioi_tinh IN ('Nam', 'Nữ', 'Khác'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS mon_hoc (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 ma_mon VARCHAR(30) NOT NULL UNIQUE,
 ten_mon VARCHAR(160) NOT NULL,
 so_tin_chi INT NOT NULL,
 mo_ta VARCHAR(500),
 CONSTRAINT ck_tin_chi CHECK (so_tin_chi > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hoc_ky (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 ten_hoc_ky VARCHAR(60) NOT NULL,
 nam_bat_dau INT NOT NULL,
 nam_ket_thuc INT NOT NULL,
 ngay_bat_dau DATE NOT NULL,
 ngay_ket_thuc DATE NOT NULL,
 CONSTRAINT uq_hoc_ky UNIQUE (ten_hoc_ky, nam_bat_dau, nam_ket_thuc),
 CONSTRAINT ck_nam_hoc CHECK (nam_ket_thuc = nam_bat_dau + 1),
 CONSTRAINT ck_ngay_hoc CHECK (ngay_ket_thuc >= ngay_bat_dau)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ke_hoach_hoc_tap (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 sinh_vien_id BIGINT NOT NULL,
 mon_hoc_id BIGINT NOT NULL,
 hoc_ky_id BIGINT NOT NULL,
 ghi_chu VARCHAR(500),
 CONSTRAINT fk_kh_sv FOREIGN KEY (sinh_vien_id) REFERENCES sinh_vien(id) ON DELETE RESTRICT,
 CONSTRAINT fk_kh_mon FOREIGN KEY (mon_hoc_id) REFERENCES mon_hoc(id) ON DELETE RESTRICT,
 CONSTRAINT fk_kh_hk FOREIGN KEY (hoc_ky_id) REFERENCES hoc_ky(id) ON DELETE RESTRICT,
 CONSTRAINT uq_ke_hoach UNIQUE (sinh_vien_id, mon_hoc_id, hoc_ky_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tai_khoan (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 ten_dang_nhap VARCHAR(30) NOT NULL UNIQUE,
 ho_ten VARCHAR(120) NOT NULL,
 mat_khau_bam VARCHAR(255) NOT NULL,
 vai_tro VARCHAR(10) NOT NULL DEFAULT 'USER',
 sinh_vien_id BIGINT NULL,
 ngay_tao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT ck_vai_tro CHECK (vai_tro IN ('ADMIN','USER')),
 CONSTRAINT fk_tai_khoan_sv FOREIGN KEY (sinh_vien_id) REFERENCES sinh_vien(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
