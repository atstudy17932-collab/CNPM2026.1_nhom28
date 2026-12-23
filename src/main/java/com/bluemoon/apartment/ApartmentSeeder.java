package com.bluemoon.apartment;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dữ liệu mẫu phong phú: 15 căn hộ (tầng 5–9) và 60 cư dân đầy đủ 100% trường thông tin
 * (mã cư dân, CCCD hợp lệ, SĐT, quan hệ nhiều thế hệ, trạng thái Thường trú/Tạm trú/Tạm vắng,
 * ảnh đại diện SVG, lịch sử đổi chủ hộ và lịch sử cư trú chi tiết).
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class ApartmentSeeder implements CommandLineRunner {
    private final ApartmentRepository apartments;
    private final ApartmentOwnerRepository owners;
    private final ResidentRepository residents;
    private final ResidenceHistoryRepository histories;

    private record SeedMember(String fullName, String relation, String phone, String idNumber,
                              ResidenceStatus status, LocalDate fromDate, String avatarUrl,
                              String note, ResidenceStatus prevStatus, LocalDate prevFrom, String prevNote) {
        SeedMember(String fullName, String relation, String phone, String idNumber,
                   ResidenceStatus status, LocalDate fromDate, String avatarUrl, String note) {
            this(fullName, relation, phone, idNumber, status, fromDate, avatarUrl, note, null, null, null);
        }
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (apartments.count() == 0) {
            seedRichSampleData();
            return;
        }
        repairExistingData();
    }

    private void seedRichSampleData() {
        // 1. Căn hộ 501 – Có lịch sử đổi chủ hộ (5 bản ghi cư dân: 3 hiện tại + 2 chủ cũ)
        Apartment a501 = saveApartment("501", 5, "62.50", "/avatars/apt-1.svg", 3);
        saveOwner(a501, "Phạm Văn Hiếu", "0912000501", "001085000501", LocalDate.of(2023, 6, 1), LocalDate.of(2025, 1, 15));
        saveOwner(a501, "Nguyễn Hoàng Nam", "0913000501", "001090000501", LocalDate.of(2025, 1, 15), null);
        seedMembers(a501, List.of(
                new SeedMember("Nguyễn Hoàng Nam", "Chủ hộ", "0913000501", "001090000501",
                        ResidenceStatus.PERMANENT, LocalDate.of(2025, 1, 15), "/avatars/res-1.svg", "Nhận chuyển nhượng căn hộ 501"),
                new SeedMember("Trần Thị Thu Hà", "Vợ", "0913000502", "001192000502",
                        ResidenceStatus.PERMANENT, LocalDate.of(2025, 1, 15), "/avatars/res-2.svg", "Chuyển về ở cùng chủ hộ"),
                new SeedMember("Nguyễn Gia Bảo", "Con", "0913000503", "001215000503",
                        ResidenceStatus.PERMANENT, LocalDate.of(2025, 1, 15), "/avatars/res-3.svg", "Đăng ký thường trú theo gia đình"),
                new SeedMember("Phạm Văn Hiếu", "Chủ hộ cũ", "0912000501", "001085000501",
                        ResidenceStatus.TEMP_ABSENT, LocalDate.of(2025, 1, 15), "/avatars/res-8.svg",
                        "Đổi chủ hộ căn hộ 501: quan hệ đổi thành \"Chủ hộ cũ\"",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "Chủ hộ ban đầu căn hộ 501"),
                new SeedMember("Phạm Minh Quân", "Con (chủ cũ)", "0912000502", "001210000504",
                        ResidenceStatus.TEMP_ABSENT, LocalDate.of(2025, 1, 15), "/avatars/res-7.svg",
                        "Đổi chủ hộ căn hộ 501: chuyển theo chủ hộ cũ",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "Thành viên hộ gia đình ban đầu")
        ));

        // 2. Căn hộ 502 (4 cư dân)
        Apartment a502 = saveApartment("502", 5, "74.00", "/avatars/apt-2.svg", 4);
        saveOwner(a502, "Nguyễn Thị Kim Thoa", "0912000505", "031188000505", LocalDate.of(2023, 6, 1), null);
        seedMembers(a502, List.of(
                new SeedMember("Nguyễn Thị Kim Thoa", "Chủ hộ", "0912000505", "031188000505",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-2.svg", "Chủ hộ ban đầu căn hộ 502"),
                new SeedMember("Lê Quang Minh", "Chồng", "0912000506", "031086000506",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-1.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Lê Ngọc Khánh", "Con", "0912000507", "031312000507",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-4.svg", "Học sinh tiểu học thường trú"),
                new SeedMember("Lê Tuấn Kiệt", "Con", "0912000508", "031216000508",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-3.svg", "Thường trú cùng gia đình")
        ));

        // 3. Căn hộ 503 (5 cư dân – có thành viên tạm vắng đi công tác)
        Apartment a503 = saveApartment("503", 5, "88.50", "/avatars/apt-3.svg", 5);
        saveOwner(a503, "Hoàng Văn Dũng", "0912000509", "036082000509", LocalDate.of(2023, 7, 10), null);
        seedMembers(a503, List.of(
                new SeedMember("Hoàng Văn Dũng", "Chủ hộ", "0912000509", "036082000509",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 7, 10), "/avatars/res-1.svg", "Chủ hộ ban đầu căn hộ 503"),
                new SeedMember("Đỗ Thị Mai Lan", "Vợ", "0912000510", "036184000510",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 7, 10), "/avatars/res-2.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Hoàng Văn Thành", "Ông", "0912000511", "036055000511",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 7, 10), "/avatars/res-8.svg", "Người cao tuổi thường trú"),
                new SeedMember("Nguyễn Thị Nhung", "Bà", "0912000512", "036158000512",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 7, 10), "/avatars/res-6.svg", "Người cao tuổi thường trú"),
                new SeedMember("Hoàng Đức Anh", "Con", "0912000513", "036204000513",
                        ResidenceStatus.TEMP_ABSENT, LocalDate.of(2026, 9, 1), "/avatars/res-5.svg",
                        "Đi công tác dài hạn tại Đà Nẵng",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 7, 10), "Thường trú ban đầu tại 503")
        ));

        // 4. Căn hộ 601 (4 cư dân)
        Apartment a601 = saveApartment("601", 6, "65.00", "/avatars/apt-4.svg", 4);
        saveOwner(a601, "Vũ Quang Vĩnh", "0981000601", "001089000601", LocalDate.of(2023, 8, 1), null);
        seedMembers(a601, List.of(
                new SeedMember("Vũ Quang Vĩnh", "Chủ hộ", "0981000601", "001089000601",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 8, 1), "/avatars/res-1.svg", "Chủ hộ ban đầu căn hộ 601"),
                new SeedMember("Bùi Thị Hồng Hạnh", "Vợ", "0981000602", "001191000602",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 8, 1), "/avatars/res-2.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Vũ Đình Hùng", "Bố", "0981000603", "001060000603",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 8, 1), "/avatars/res-8.svg", "Thường trú cùng gia đình con trai"),
                new SeedMember("Vũ Khánh Linh", "Con", "0981000604", "001317000604",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 8, 1), "/avatars/res-4.svg", "Thường trú cùng gia đình")
        ));

        // 5. Căn hộ 602 (3 cư dân – hộ thuê nhà đăng ký tạm trú)
        Apartment a602 = saveApartment("602", 6, "70.50", "/avatars/apt-5.svg", 3);
        saveOwner(a602, "Trần Bảo An", "0981000605", "038091000605", LocalDate.of(2024, 2, 1), null);
        seedMembers(a602, List.of(
                new SeedMember("Trần Bảo An", "Chủ hộ", "0981000605", "038091000605",
                        ResidenceStatus.TEMP_RESIDENT, LocalDate.of(2024, 2, 1), "/avatars/res-5.svg", "Đăng ký tạm trú dài hạn tại 602"),
                new SeedMember("Đặng Hoàng Sơn", "Chồng", "0981000606", "038089000606",
                        ResidenceStatus.TEMP_RESIDENT, LocalDate.of(2024, 2, 1), "/avatars/res-7.svg", "Đăng ký tạm trú cùng chủ hộ"),
                new SeedMember("Đặng Minh Khôi", "Con", "0981000607", "038219000607",
                        ResidenceStatus.TEMP_RESIDENT, LocalDate.of(2024, 2, 1), "/avatars/res-3.svg", "Tạm trú theo bố mẹ")
        ));

        // 6. Căn hộ 603 (5 cư dân)
        Apartment a603 = saveApartment("603", 6, "92.00", "/avatars/apt-1.svg", 5);
        saveOwner(a603, "Lê Minh Châu", "0981000608", "040083000608", LocalDate.of(2023, 6, 15), null);
        seedMembers(a603, List.of(
                new SeedMember("Lê Minh Châu", "Chủ hộ", "0981000608", "040083000608",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 15), "/avatars/res-1.svg", "Chủ hộ ban đầu căn hộ 603"),
                new SeedMember("Phan Thị Thanh Tâm", "Vợ", "0981000609", "040185000609",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 15), "/avatars/res-2.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Trần Thị Hoa", "Mẹ", "0981000610", "040157000610",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 15), "/avatars/res-6.svg", "Thường trú cùng gia đình"),
                new SeedMember("Lê Quốc Đạt", "Con", "0981000611", "040207000611",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 15), "/avatars/res-3.svg", "Sinh viên đại học thường trú"),
                new SeedMember("Lê Bảo Ngọc", "Cháu", "0981000612", "040320000612",
                        ResidenceStatus.PERMANENT, LocalDate.of(2024, 5, 10), "/avatars/res-4.svg", "Đăng ký thường trú cùng ông bà")
        ));

        // 7. Căn hộ 701 (4 cư dân)
        Apartment a701 = saveApartment("701", 7, "68.00", "/avatars/apt-2.svg", 4);
        saveOwner(a701, "Đỗ Thanh Hương", "0903000701", "048187000701", LocalDate.of(2023, 9, 1), null);
        seedMembers(a701, List.of(
                new SeedMember("Đỗ Thanh Hương", "Chủ hộ", "0903000701", "048187000701",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 9, 1), "/avatars/res-2.svg", "Chủ hộ ban đầu căn hộ 701"),
                new SeedMember("Ngô Văn Hải", "Chồng", "0903000702", "048085000702",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 9, 1), "/avatars/res-1.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Đỗ Minh Tuấn", "Anh", "0903000703", "048083000703",
                        ResidenceStatus.TEMP_RESIDENT, LocalDate.of(2025, 3, 1), "/avatars/res-7.svg", "Tạm trú hỗ trợ công việc gia đình"),
                new SeedMember("Ngô Thảo Vy", "Con", "0903000704", "048314000704",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 9, 1), "/avatars/res-4.svg", "Thường trú cùng gia đình")
        ));

        // 8. Căn hộ 702 – Có lịch sử đổi chủ hộ lần 2 (4 cư dân: 3 hiện tại + 1 chủ cũ)
        Apartment a702 = saveApartment("702", 7, "76.50", "/avatars/apt-3.svg", 3);
        saveOwner(a702, "Ngô Đức Long", "0903000705", "001084000705", LocalDate.of(2023, 6, 1), LocalDate.of(2025, 6, 1));
        saveOwner(a702, "Cao Minh Đức", "0904000705", "001091000706", LocalDate.of(2025, 6, 1), null);
        seedMembers(a702, List.of(
                new SeedMember("Cao Minh Đức", "Chủ hộ", "0904000705", "001091000706",
                        ResidenceStatus.PERMANENT, LocalDate.of(2025, 6, 1), "/avatars/res-5.svg", "Nhận chuyển nhượng căn hộ 702"),
                new SeedMember("Lương Thị Phương", "Vợ", "0904000706", "001193000707",
                        ResidenceStatus.PERMANENT, LocalDate.of(2025, 6, 1), "/avatars/res-2.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Cao Gia Huy", "Con", "0904000707", "001218000708",
                        ResidenceStatus.PERMANENT, LocalDate.of(2025, 6, 1), "/avatars/res-3.svg", "Thường trú cùng gia đình"),
                new SeedMember("Ngô Đức Long", "Chủ hộ cũ", "0903000705", "001084000705",
                        ResidenceStatus.TEMP_ABSENT, LocalDate.of(2025, 6, 1), "/avatars/res-8.svg",
                        "Đổi chủ hộ căn hộ 702: quan hệ đổi thành \"Chủ hộ cũ\"",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "Chủ hộ ban đầu căn hộ 702")
        ));

        // 9. Căn hộ 703 (4 cư dân)
        Apartment a703 = saveApartment("703", 7, "85.00", "/avatars/apt-4.svg", 4);
        saveOwner(a703, "Bùi Thị Lan Anh", "0903000709", "079186000709", LocalDate.of(2023, 10, 1), null);
        seedMembers(a703, List.of(
                new SeedMember("Bùi Thị Lan Anh", "Chủ hộ", "0903000709", "079186000709",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 10, 1), "/avatars/res-2.svg", "Chủ hộ ban đầu căn hộ 703"),
                new SeedMember("Trịnh Văn Hùng", "Chồng", "0903000710", "079084000710",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 10, 1), "/avatars/res-1.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Nguyễn Thị Bích", "Mẹ", "0903000711", "079160000711",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 10, 1), "/avatars/res-6.svg", "Thường trú cùng con gái"),
                new SeedMember("Trịnh Hải Đăng", "Con", "0903000712", "079213000712",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 10, 1), "/avatars/res-3.svg", "Thường trú cùng gia đình")
        ));

        // 10. Căn hộ 801 (5 cư dân – tứ đại đồng đường để kiểm chứng sắp xếp thứ bậc quan hệ)
        Apartment a801 = saveApartment("801", 8, "110.00", "/avatars/apt-5.svg", 5);
        saveOwner(a801, "Phan Quốc Bảo", "0356000801", "001081000801", LocalDate.of(2023, 6, 1), null);
        seedMembers(a801, List.of(
                new SeedMember("Phan Quốc Bảo", "Chủ hộ", "0356000801", "001081000801",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-1.svg", "Chủ hộ ban đầu căn hộ 801"),
                new SeedMember("Võ Thị Ngọc Mai", "Vợ", "0356000802", "001183000802",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-2.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Phan Văn Khang", "Cụ", "0356000803", "001038000803",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-8.svg", "Cụ cao niên thường trú cùng gia đình"),
                new SeedMember("Phan Đình Trọng", "Bố", "0356000804", "001059000804",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-7.svg", "Thường trú cùng gia đình"),
                new SeedMember("Phan Minh Thư", "Con", "0356000805", "001309000805",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 1), "/avatars/res-4.svg", "Thường trú cùng gia đình")
        ));

        // 11. Căn hộ 802 (3 cư dân – có người tạm trú)
        Apartment a802 = saveApartment("802", 8, "66.00", "/avatars/apt-1.svg", 3);
        saveOwner(a802, "Đặng Mai Anh", "0356000806", "031193000806", LocalDate.of(2024, 1, 5), null);
        seedMembers(a802, List.of(
                new SeedMember("Đặng Mai Anh", "Chủ hộ", "0356000806", "031193000806",
                        ResidenceStatus.PERMANENT, LocalDate.of(2024, 1, 5), "/avatars/res-2.svg", "Chủ hộ ban đầu căn hộ 802"),
                new SeedMember("Đặng Quốc Huy", "Em", "0356000807", "031097000807",
                        ResidenceStatus.TEMP_RESIDENT, LocalDate.of(2025, 9, 1), "/avatars/res-5.svg", "Tạm trú làm việc tại Hà Nội"),
                new SeedMember("Đặng Gia Hân", "Cháu", "0356000808", "031321000808",
                        ResidenceStatus.TEMP_RESIDENT, LocalDate.of(2025, 9, 1), "/avatars/res-4.svg", "Tạm trú cùng gia đình cô")
        ));

        // 12. Căn hộ 803 (4 cư dân – có con đi du học tạm vắng)
        Apartment a803 = saveApartment("803", 8, "95.50", "/avatars/apt-2.svg", 4);
        saveOwner(a803, "Dương Văn Tú", "0356000809", "036079000809", LocalDate.of(2023, 6, 20), null);
        seedMembers(a803, List.of(
                new SeedMember("Dương Văn Tú", "Chủ hộ", "0356000809", "036079000809",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 20), "/avatars/res-1.svg", "Chủ hộ ban đầu căn hộ 803"),
                new SeedMember("Hoàng Thị Yến", "Vợ", "0356000810", "036181000810",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 20), "/avatars/res-2.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Dương Quang Huy", "Con", "0356000811", "036205000811",
                        ResidenceStatus.TEMP_ABSENT, LocalDate.of(2026, 8, 15), "/avatars/res-7.svg",
                        "Tạm vắng đi du học tại Nhật Bản",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 20), "Thường trú cùng gia đình"),
                new SeedMember("Dương Bảo Trâm", "Con", "0356000812", "036311000812",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 6, 20), "/avatars/res-4.svg", "Học sinh THCS thường trú")
        ));

        // 13. Căn hộ 901 (4 cư dân)
        Apartment a901 = saveApartment("901", 9, "105.00", "/avatars/apt-3.svg", 4);
        saveOwner(a901, "Tạ Thị Minh Nguyệt", "0868000901", "001185000901", LocalDate.of(2023, 11, 1), null);
        seedMembers(a901, List.of(
                new SeedMember("Tạ Thị Minh Nguyệt", "Chủ hộ", "0868000901", "001185000901",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 11, 1), "/avatars/res-2.svg", "Chủ hộ ban đầu căn hộ 901"),
                new SeedMember("Chu Mạnh Cường", "Chồng", "0868000902", "001083000902",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 11, 1), "/avatars/res-1.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Tạ Thị Xuân", "Bà", "0868000903", "001156000903",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 11, 1), "/avatars/res-6.svg", "Người cao tuổi thường trú"),
                new SeedMember("Chu Khánh An", "Con", "0868000904", "001315000904",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 11, 1), "/avatars/res-3.svg", "Thường trú cùng gia đình")
        ));

        // 14. Căn hộ 902 (3 cư dân)
        Apartment a902 = saveApartment("902", 9, "78.00", "/avatars/apt-4.svg", 3);
        saveOwner(a902, "Mai Xuân Trường", "0868000905", "038088000905", LocalDate.of(2024, 3, 10), null);
        seedMembers(a902, List.of(
                new SeedMember("Mai Xuân Trường", "Chủ hộ", "0868000905", "038088000905",
                        ResidenceStatus.PERMANENT, LocalDate.of(2024, 3, 10), "/avatars/res-1.svg", "Chủ hộ ban đầu căn hộ 902"),
                new SeedMember("Lý Thị Thanh Huyền", "Vợ", "0868000906", "038190000906",
                        ResidenceStatus.PERMANENT, LocalDate.of(2024, 3, 10), "/avatars/res-2.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Mai Ngọc Diệp", "Con", "0868000907", "038318000907",
                        ResidenceStatus.PERMANENT, LocalDate.of(2024, 3, 10), "/avatars/res-4.svg", "Thường trú cùng gia đình")
        ));

        // 15. Căn hộ 903 (3 cư dân – Penthouse tầng 9)
        Apartment a903 = saveApartment("903", 9, "125.50", "/avatars/apt-5.svg", 3);
        saveOwner(a903, "Đinh Công Mạnh", "0868000908", "079080000908", LocalDate.of(2023, 12, 1), null);
        seedMembers(a903, List.of(
                new SeedMember("Đinh Công Mạnh", "Chủ hộ", "0868000908", "079080000908",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 12, 1), "/avatars/res-1.svg", "Chủ hộ ban đầu căn hộ 903"),
                new SeedMember("Hà Thị Minh Châu", "Vợ", "0868000909", "079183000909",
                        ResidenceStatus.PERMANENT, LocalDate.of(2023, 12, 1), "/avatars/res-2.svg", "Thường trú cùng chủ hộ"),
                new SeedMember("Đinh Thị Bích Ngọc", "Chị", "0868000910", "079178000910",
                        ResidenceStatus.PERMANENT, LocalDate.of(2024, 4, 1), "/avatars/res-6.svg", "Chuyển về thường trú cùng gia đình em trai")
        ));
    }

    private Apartment saveApartment(String code, int floorNo, String area, String avatarUrl, int residentCount) {
        Apartment a = new Apartment(code, floorNo, new BigDecimal(area));
        a.setAvatarUrl(avatarUrl);
        a.setResidentCount(residentCount);
        return apartments.save(a);
    }

    private void saveOwner(Apartment a, String name, String phone, String idNumber, LocalDate fromDate, LocalDate toDate) {
        ApartmentOwner o = new ApartmentOwner(a, name, phone, idNumber, fromDate);
        o.setToDate(toDate);
        owners.save(o);
    }

    private void seedMembers(Apartment a, List<SeedMember> members) {
        for (SeedMember m : members) {
            Resident r = new Resident();
            r.setResidentCode(ResidentCodeGenerator.generateUnique(residents));
            r.setApartment(a);
            r.setFullName(m.fullName());
            r.setRelation(m.relation());
            r.setPhone(m.phone());
            r.setIdNumber(m.idNumber());
            r.setStatus(m.status());
            r.setAvatarUrl(m.avatarUrl());
            residents.save(r);

            if (m.prevStatus() != null && m.prevFrom() != null) {
                ResidenceHistory prev = new ResidenceHistory();
                prev.setResident(r);
                prev.setStatus(m.prevStatus());
                prev.setFromDate(m.prevFrom());
                prev.setToDate(m.fromDate());
                prev.setNote(m.prevNote());
                histories.save(prev);
            }

            ResidenceHistory cur = new ResidenceHistory();
            cur.setResident(r);
            cur.setStatus(m.status());
            cur.setFromDate(m.fromDate());
            cur.setToDate(null);
            cur.setNote(m.note());
            histories.save(cur);
        }
    }

    /** Đồng bộ và sửa chữa dữ liệu nếu DB đã tồn tại từ trước. */
    private void repairExistingData() {
        for (ApartmentOwner currentOwner : owners.findByToDateIsNull()) {
            Apartment a = currentOwner.getApartment();
            List<Resident> aptResidents = residents.findByApartmentId(a.getId());
            Resident matched = null;
            for (Resident r : aptResidents) {
                boolean sameName = r.getFullName() != null && r.getFullName().equalsIgnoreCase(currentOwner.getOwnerName());
                if (sameName) {
                    matched = r;
                    if (!ResidentService.isCurrentHeadRelation(r.getRelation())) {
                        r.setRelation("Chủ hộ");
                    }
                    if ((r.getPhone() == null || r.getPhone().isBlank()) && currentOwner.getPhone() != null && !currentOwner.getPhone().isBlank()) {
                        r.setPhone(currentOwner.getPhone());
                    } else if ((currentOwner.getPhone() == null || currentOwner.getPhone().isBlank()) && r.getPhone() != null && !r.getPhone().isBlank()) {
                        currentOwner.setPhone(r.getPhone());
                    }
                    if ((r.getIdNumber() == null || r.getIdNumber().isBlank()) && currentOwner.getIdNumber() != null && !currentOwner.getIdNumber().isBlank()) {
                        r.setIdNumber(currentOwner.getIdNumber());
                    } else if ((currentOwner.getIdNumber() == null || currentOwner.getIdNumber().isBlank()) && r.getIdNumber() != null && !r.getIdNumber().isBlank()) {
                        currentOwner.setIdNumber(r.getIdNumber());
                    }
                } else if (ResidentService.isCurrentHeadRelation(r.getRelation())) {
                    r.setRelation("Chủ hộ cũ");
                }
            }
            if (matched == null) {
                Resident r = new Resident();
                r.setResidentCode(ResidentCodeGenerator.generateUnique(residents));
                r.setApartment(a);
                r.setFullName(currentOwner.getOwnerName());
                r.setPhone(currentOwner.getPhone());
                r.setIdNumber(currentOwner.getIdNumber());
                r.setRelation("Chủ hộ");
                r.setStatus(ResidenceStatus.PERMANENT);
                r.setAvatarUrl("/avatars/res-1.svg");
                residents.save(r);

                ResidenceHistory h = new ResidenceHistory();
                h.setResident(r);
                h.setStatus(ResidenceStatus.PERMANENT);
                h.setFromDate(currentOwner.getFromDate() != null ? currentOwner.getFromDate() : LocalDate.now());
                h.setNote("Đồng bộ từ chủ hộ");
                histories.save(h);
            }
            if (a.getResidentCount() == null) {
                long count = residents.findByApartmentId(a.getId()).stream()
                        .filter(r -> !ResidentService.isOldHouseholdRelation(r.getRelation()))
                        .count();
                a.setResidentCount((int) count);
            }
        }
        for (Apartment a : apartments.findAll()) {
            if (a.getResidentCount() == null) {
                a.setResidentCount(residents.findByApartmentId(a.getId()).size());
            }
        }
        for (Resident r : residents.findAll()) {
            if (r.getResidentCode() == null || r.getResidentCode().isBlank()) {
                r.setResidentCode(ResidentCodeGenerator.generateUnique(residents));
                residents.save(r);
            }
        }
    }
}
