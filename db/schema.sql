-- BlueMoon: lược đồ CSDL (MySQL 8). Không ai tự ý đổi tên bảng/cột; cần đổi thì báo cả nhóm.
CREATE DATABASE IF NOT EXISTS bluemoon CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bluemoon;

-- ===== Người 1: tài khoản và nhật ký =====
CREATE TABLE IF NOT EXISTS account (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  role ENUM('CHAIR','ACCOUNTANT') NOT NULL,
  status ENUM('ACTIVE','LOCKED') NOT NULL DEFAULT 'ACTIVE',
  must_change_pw TINYINT(1) NOT NULL DEFAULT 1,
  failed_attempts INT NOT NULL DEFAULT 0,
  locked_until DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS audit_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  username VARCHAR(50),
  action VARCHAR(50) NOT NULL,
  detail VARCHAR(500)
);

-- ===== Người 2: căn hộ và nhân khẩu =====
CREATE TABLE IF NOT EXISTS apartment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  floor_no INT NOT NULL,
  area DECIMAL(10,2) NOT NULL CHECK (area > 0),
  status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE'
);
CREATE TABLE IF NOT EXISTS apartment_owner (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  apartment_id BIGINT NOT NULL,
  owner_name VARCHAR(100) NOT NULL,
  phone VARCHAR(20),
  from_date DATE NOT NULL,
  to_date DATE NULL,                       -- NULL = chủ hộ hiện tại
  FOREIGN KEY (apartment_id) REFERENCES apartment(id)
);
CREATE TABLE IF NOT EXISTS resident (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  apartment_id BIGINT NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  id_number VARCHAR(20) UNIQUE,
  relation VARCHAR(50),
  status ENUM('PERMANENT','TEMP_RESIDENT','TEMP_ABSENT','MOVED_OUT') NOT NULL DEFAULT 'PERMANENT',
  FOREIGN KEY (apartment_id) REFERENCES apartment(id)
);
CREATE TABLE IF NOT EXISTS residence_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  resident_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL,
  from_date DATE NOT NULL,
  to_date DATE NULL,
  note VARCHAR(200),
  FOREIGN KEY (resident_id) REFERENCES resident(id)
);

-- ===== Người 3: loại phí, đơn giá, khoản phải thu =====
CREATE TABLE IF NOT EXISTS fee_type (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS fee_rate (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  fee_type_id BIGINT NOT NULL,
  unit_price DECIMAL(18,3) NOT NULL CHECK (unit_price > 0),   -- đồng/m2/tháng
  effective_from DATE NOT NULL,
  FOREIGN KEY (fee_type_id) REFERENCES fee_type(id)
);
CREATE TABLE IF NOT EXISTS fee_assessment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  apartment_id BIGINT NOT NULL,
  fee_type_id BIGINT NOT NULL,
  period CHAR(7) NOT NULL,                                     -- 'YYYY-MM'
  amount DECIMAL(18,3) NOT NULL,
  paid_amount DECIMAL(18,3) NOT NULL DEFAULT 0,                -- chỉ Người 4 được sửa cột này
  UNIQUE KEY uq_assess (apartment_id, fee_type_id, period),
  FOREIGN KEY (apartment_id) REFERENCES apartment(id),
  FOREIGN KEY (fee_type_id) REFERENCES fee_type(id)
);

-- ===== Người 5: đợt quỹ tự nguyện =====
CREATE TABLE IF NOT EXISTS fund_campaign (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(150) NOT NULL,
  description VARCHAR(300),
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  CHECK (end_date >= start_date)
);

-- ===== Người 4: thu tiền và biên lai =====
CREATE TABLE IF NOT EXISTS payment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  apartment_id BIGINT NOT NULL,
  total_amount DECIMAL(18,3) NOT NULL,
  method ENUM('CASH','BANK') NOT NULL,
  created_by VARCHAR(50) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (apartment_id) REFERENCES apartment(id)
);
CREATE TABLE IF NOT EXISTS payment_allocation (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  payment_id BIGINT NOT NULL,
  assessment_id BIGINT NULL,        -- khoản phí bắt buộc
  campaign_id BIGINT NULL,          -- hoặc đợt quỹ tự nguyện
  amount DECIMAL(18,3) NOT NULL CHECK (amount > 0),
  FOREIGN KEY (payment_id) REFERENCES payment(id),
  FOREIGN KEY (assessment_id) REFERENCES fee_assessment(id),
  FOREIGN KEY (campaign_id) REFERENCES fund_campaign(id)
);
CREATE TABLE IF NOT EXISTS receipt (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  receipt_no VARCHAR(20) NOT NULL UNIQUE,
  allocation_id BIGINT NOT NULL UNIQUE,                        -- mỗi phân bổ đúng một phiếu thu
  issued_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  status ENUM('ISSUED','VOID') NOT NULL DEFAULT 'ISSUED',
  print_count INT NOT NULL DEFAULT 0,
  void_reason VARCHAR(300),
  voided_by VARCHAR(50),
  voided_at DATETIME NULL,
  FOREIGN KEY (allocation_id) REFERENCES payment_allocation(id)
);
