-- Dữ liệu mẫu để mỗi người chạy thử phần của mình. Tài khoản mặc định do chương trình tự tạo
-- khi chạy lần đầu (truongbqt/admin123, ketoan/ketoan123).
USE bluemoon;
INSERT INTO fee_type(code,name) VALUES ('SERVICE','Phí dịch vụ'),('MGMT','Phí quản lý');
INSERT INTO fee_rate(fee_type_id,unit_price,effective_from) VALUES (1,5000,'2026-01-01'),(2,7000,'2026-01-01');
INSERT INTO apartment(code,floor_no,area) VALUES
 ('501',5,55),('502',5,68),('503',5,80),('601',6,60),('602',6,73),('603',6,85),
 ('701',7,55),('702',7,68),('703',7,80),('801',8,65),('802',8,78),('803',8,90);
INSERT INTO apartment_owner(apartment_id,owner_name,phone,from_date) VALUES
 (1,'Phạm Văn Hiếu','0912345601','2023-06-01'),(2,'Nguyễn Thị Kim Thoa','0912345602','2023-06-01'),
 (3,'Hoàng Thúy Hà','0912345603','2023-06-01'),(4,'Vũ Quang Vĩnh','0912345604','2023-06-01'),
 (5,'Trần Bảo An','0912345605','2023-06-01'),(6,'Lê Minh Châu','0912345606','2023-06-01'),
 (7,'Đỗ Thanh Hương','0912345607','2023-06-01'),(8,'Ngô Đức Long','0912345608','2023-06-01'),
 (9,'Bùi Thị Lan','0912345609','2023-06-01'),(10,'Phan Quốc Bảo','0912345610','2023-06-01'),
 (11,'Đặng Mai Anh','0912345611','2023-06-01'),(12,'Dương Văn Tú','0912345612','2023-06-01');
INSERT INTO resident(apartment_id,full_name,id_number,relation,status) VALUES
 (1,'Phạm Văn Hiếu','001090000001','Chủ hộ','PERMANENT'),(1,'Nguyễn Thu Hà','001092000002','Vợ','PERMANENT'),
 (2,'Nguyễn Thị Kim Thoa','001085000003','Chủ hộ','PERMANENT'),(2,'Trần Văn Nam','001000000004','Người thuê','TEMP_RESIDENT');
-- Khoản phải thu mẫu cho kỳ 2026-10 và 2026-11 (diện tích x đơn giá)
INSERT INTO fee_assessment(apartment_id,fee_type_id,period,amount)
 SELECT a.id,t.id,p.period,ROUND(a.area*r.unit_price,3)
 FROM apartment a JOIN fee_type t JOIN fee_rate r ON r.fee_type_id=t.id
 JOIN (SELECT '2026-10' period UNION SELECT '2026-11') p;
INSERT INTO fund_campaign(name,description,start_date,end_date) VALUES
 ('Quỹ vì người nghèo','Vận động cuối năm','2026-01-01','2027-12-31');
