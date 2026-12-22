package com.bluemoon.fee;

import com.bluemoon.apartment.Apartment;
import com.bluemoon.apartment.ApartmentRepository;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import com.bluemoon.fee.dto.DebtRow;
import com.bluemoon.fee.dto.RoomFeeSummary;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests cho module Fee (Người 3):
 * Phủ TC-03, TC-04, TC-17, BR-04, BR-05, BR-06, FR-011, FR-026, NFR-012.
 */
@ExtendWith(MockitoExtension.class)
class FeeServiceTest {

    @Mock
    private FeeTypeRepository types;
    @Mock
    private FeeRateRepository rates;
    @Mock
    private FeeAssessmentRepository assessments;
    @Mock
    private ApartmentRepository apartments;
    @Mock
    private AuditService audit;

    @InjectMocks
    private FeeService feeService;

    private FeeType serviceType;
    private FeeType mgmtType;

    @BeforeEach
    void setUp() {
        serviceType = new FeeType("SERVICE", "Phí dịch vụ");
        serviceType.setId(1L);
        mgmtType = new FeeType("MGMT", "Phí quản lý");
        mgmtType.setId(2L);
    }

    // ==================== BR-04: Cảnh báo đơn giá ngoài khoảng tham chiếu ====================

    @Test
    @DisplayName("BR-04: SERVICE ngoài khoảng [2.500, 16.500] ném RateOutOfRangeException khi chưa xác nhận")
    void addRate_serviceOutOfRange_withoutConfirm_throwsWarning() {
        when(types.findById(1L)).thenReturn(Optional.of(serviceType));
        when(rates.existsByFeeTypeIdAndEffectiveFrom(eq(1L), any())).thenReturn(false);

        assertThatThrownBy(() -> feeService.addRate(1L, new BigDecimal("2000"), LocalDate.of(2026, 6, 1)))
                .isInstanceOf(RateOutOfRangeException.class)
                .hasMessageContaining("2.500")
                .hasMessageContaining("16.500");

        assertThatThrownBy(() -> feeService.addRate(1L, new BigDecimal("20000"), LocalDate.of(2026, 6, 1)))
                .isInstanceOf(RateOutOfRangeException.class);

        verify(rates, never()).save(any());
    }

    @Test
    @DisplayName("BR-04: MGMT < 7.000 ném RateOutOfRangeException khi chưa xác nhận, lưu được khi confirmed=true")
    void addRate_mgmtBelowMin_requiresConfirmThenSaves() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        when(types.findById(2L)).thenReturn(Optional.of(mgmtType));
        when(rates.existsByFeeTypeIdAndEffectiveFrom(2L, from)).thenReturn(false);

        assertThatThrownBy(() -> feeService.addRate(2L, new BigDecimal("6500"), from, false))
                .isInstanceOf(RateOutOfRangeException.class)
                .hasMessageContaining("7.000");

        feeService.addRate(2L, new BigDecimal("6500"), from, true);

        ArgumentCaptor<FeeRate> captor = ArgumentCaptor.forClass(FeeRate.class);
        verify(rates).save(captor.capture());
        assertThat(captor.getValue().getUnitPrice()).isEqualByComparingTo("6500.000");
        verify(audit).log(eq("RATE_ADD"), contains("Xác nhận ngoài khoảng tham chiếu"));
    }

    @Test
    @DisplayName("BR-04 + BR-06: Đơn giá trong khoảng tham chiếu lưu trực tiếp và làm tròn 3 chữ số thập phân")
    void addRate_inRange_savesAndRoundsTo3Decimals() {
        LocalDate from = LocalDate.of(2026, 5, 1);
        when(types.findById(1L)).thenReturn(Optional.of(serviceType));
        when(rates.existsByFeeTypeIdAndEffectiveFrom(1L, from)).thenReturn(false);

        feeService.addRate(1L, new BigDecimal("5000.1236"), from);

        ArgumentCaptor<FeeRate> captor = ArgumentCaptor.forClass(FeeRate.class);
        verify(rates).save(captor.capture());
        assertThat(captor.getValue().getUnitPrice()).isEqualByComparingTo("5000.124");
    }

    // ==================== BR-05: Không ghi đè kỳ cũ & chặn trùng ngày hiệu lực ====================

    @Test
    @DisplayName("BR-05: Chặn trùng (fee_type_id, effective_from)")
    void addRate_duplicateEffectiveDate_throwsBusinessException() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        when(types.findById(1L)).thenReturn(Optional.of(serviceType));
        when(rates.existsByFeeTypeIdAndEffectiveFrom(1L, from)).thenReturn(true);

        assertThatThrownBy(() -> feeService.addRate(1L, new BigDecimal("6000"), from))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Đã tồn tại đơn giá");
    }

    @Test
    @DisplayName("BR-05: Kỳ cũ dùng đơn giá hiệu lực cũ, kỳ mới dùng đơn giá mới")
    void generate_usesRateEffectiveForEachPeriod() {
        Apartment apt = apartment(10L, "101", 1, "80.00");
        FeeRate oldRate = new FeeRate(serviceType, new BigDecimal("5000.000"), LocalDate.of(2026, 1, 1));
        FeeRate newRate = new FeeRate(serviceType, new BigDecimal("8000.000"), LocalDate.of(2026, 6, 1));

        when(types.findById(1L)).thenReturn(Optional.of(serviceType));
        when(rates.findFirstByFeeTypeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
                1L, LocalDate.of(2026, 5, 31))).thenReturn(Optional.of(oldRate));
        when(rates.findFirstByFeeTypeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
                1L, LocalDate.of(2026, 6, 30))).thenReturn(Optional.of(newRate));
        when(assessments.findApartmentIds(eq(1L), anyString())).thenReturn(List.of());
        when(apartments.findByActiveTrueOrderByCode()).thenReturn(List.of(apt));

        feeService.generate(1L, "2026-05");
        feeService.generate(1L, "2026-06");

        ArgumentCaptor<FeeAssessment> captor = ArgumentCaptor.forClass(FeeAssessment.class);
        verify(assessments, times(2)).save(captor.capture());
        List<FeeAssessment> saved = captor.getAllValues();
        assertThat(saved.get(0).getPeriod()).isEqualTo("2026-05");
        assertThat(saved.get(0).getAmount()).isEqualByComparingTo("400000.000");
        assertThat(saved.get(1).getPeriod()).isEqualTo("2026-06");
        assertThat(saved.get(1).getAmount()).isEqualByComparingTo("640000.000");
    }

    // ==================== TC-03, TC-04 & BR-06: Tính phí hàng loạt ====================

    @Test
    @DisplayName("TC-03 + BR-06: Tính phí = diện tích x đơn giá, làm tròn 3 chữ số, bỏ qua căn hộ đã có hoặc diện tích <= 0")
    void generate_calculatesWithRoundingAndSkipsExistingOrInvalidArea() {
        Apartment a1 = apartment(1L, "101", 1, "65.33");
        Apartment a2 = apartment(2L, "102", 1, "80.00"); // đã có khoản thu
        Apartment a3 = apartment(3L, "103", 1, "0");     // diện tích không hợp lệ

        FeeRate rate = new FeeRate(serviceType, new BigDecimal("5123.456"), LocalDate.of(2026, 1, 1));
        when(types.findById(1L)).thenReturn(Optional.of(serviceType));
        when(rates.findFirstByFeeTypeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
                1L, LocalDate.of(2026, 11, 30))).thenReturn(Optional.of(rate));
        when(assessments.findApartmentIds(1L, "2026-11")).thenReturn(List.of(2L));
        when(apartments.findByActiveTrueOrderByCode()).thenReturn(List.of(a1, a2, a3));

        int created = feeService.generate(1L, " 2026-11 ");

        assertThat(created).isEqualTo(1);
        ArgumentCaptor<FeeAssessment> captor = ArgumentCaptor.forClass(FeeAssessment.class);
        verify(assessments, times(1)).save(captor.capture());
        // 65.33 * 5123.456 = 334715.38048 -> HALF_UP 3 chữ số = 334715.380
        assertThat(captor.getValue().getAmount()).isEqualByComparingTo("334715.380");
        assertThat(captor.getValue().getPeriod()).isEqualTo("2026-11");
    }

    @Test
    @DisplayName("TC-04: Kỳ thu sai định dạng hoặc chưa có đơn giá hiệu lực phải báo lỗi")
    void generate_invalidPeriodOrMissingRate_throwsBusinessException() {
        assertThatThrownBy(() -> feeService.generate(1L, "11-2026"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("yyyy-MM");

        when(types.findById(1L)).thenReturn(Optional.of(serviceType));
        when(rates.findFirstByFeeTypeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
                1L, LocalDate.of(2025, 1, 31))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> feeService.generate(1L, "2025-01"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Chưa có đơn giá hiệu lực");
    }

    // ==================== FR-011 / UC-07: Thêm & sửa loại phí ====================

    @Test
    @DisplayName("FR-011: Thêm mới & cập nhật FeeType, chặn trùng mã")
    void feeTypeCrud_validatesAndSaves() {
        when(types.existsByCodeIgnoreCase("PARKING")).thenReturn(false);
        when(types.save(any(FeeType.class))).thenAnswer(inv -> inv.getArgument(0));

        FeeType created = feeService.createFeeType(" parking ", " Phí gửi xe ");
        assertThat(created.getCode()).isEqualTo("PARKING");
        assertThat(created.getName()).isEqualTo("Phí gửi xe");

        when(types.existsByCodeIgnoreCase("PARKING")).thenReturn(true);
        assertThatThrownBy(() -> feeService.createFeeType("PARKING", "Trùng"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã tồn tại");

        when(types.findById(1L)).thenReturn(Optional.of(serviceType));
        when(types.existsByCodeIgnoreCaseAndIdNot("SERVICE", 1L)).thenReturn(false);
        FeeType updated = feeService.updateFeeType(1L, "service", "Phí dịch vụ chung cư");
        assertThat(updated.getName()).isEqualTo("Phí dịch vụ chung cư");
    }

    // ==================== TC-17 / US-003, US-004, US-007: Tra cứu theo phòng & lọc công nợ ====================

    @Test
    @DisplayName("TC-17 / US-003 & US-004: Tra cứu theo phòng tách đúng Nợ cũ + Phí kỳ này = Tổng thanh toán")
    void lookupRoomFee_splitsPreviousDebtAndCurrentPeriodFee() {
        Apartment apt = apartment(1L, "101", 1, "70.00");
        when(apartments.findByCodeIgnoreCase("101")).thenReturn(Optional.of(apt));

        FeeAssessment oldDebt = assessment(apt, serviceType, "2026-08", "350000.000", "100000.000"); // còn 250.000
        FeeAssessment curService = assessment(apt, serviceType, "2026-12", "350000.000", "0.000");  // còn 350.000
        FeeAssessment curMgmt = assessment(apt, mgmtType, "2026-12", "490000.000", "490000.000");   // đã nộp đủ

        when(assessments.findOpenDebts(1L)).thenReturn(List.of(oldDebt, curService));
        when(assessments.findByApartmentIdAndPeriodOrderByFeeTypeIdAsc(1L, "2026-12"))
                .thenReturn(List.of(curService, curMgmt));

        RoomFeeSummary summary = feeService.lookupRoomFee(" 101 ", "2026-12");

        assertThat(summary.previousDebt()).isEqualByComparingTo("250000.000");
        assertThat(summary.currentPeriodFee()).isEqualByComparingTo("350000.000");
        assertThat(summary.totalDue()).isEqualByComparingTo("600000.000");
        assertThat(summary.previousDebts()).hasSize(1);
        assertThat(summary.currentItems()).hasSize(2);
    }

    @Test
    @DisplayName("US-003: Không tìm thấy phòng phải báo lỗi rõ ràng")
    void lookupRoomFee_unknownRoom_throwsBusinessException() {
        when(apartments.findByCodeIgnoreCase("999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> feeService.lookupRoomFee("999", "2026-12"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Không tìm thấy căn hộ");
    }

    @Test
    @DisplayName("TC-17 / US-007: Lọc công nợ quá 3 tháng, chưa nộp tháng hiện tại và theo kỳ")
    void debts_filtersCorrectly() {
        String overduePeriod = YearMonth.now().minusMonths(4).toString();
        String recentPeriod = YearMonth.now().minusMonths(1).toString();
        DebtRow overdueRow = new DebtRow("101", 4L, new BigDecimal("1200000.000"), overduePeriod);
        DebtRow recentRow = new DebtRow("102", 1L, new BigDecimal("300000.000"), recentPeriod);

        when(assessments.debtByApartment()).thenReturn(List.of(overdueRow, recentRow));
        when(assessments.debtByApartmentForPeriod("2026-11")).thenReturn(List.of(recentRow));

        assertThat(overdueRow.overdue()).isTrue();
        assertThat(recentRow.overdue()).isFalse();
        assertThat(feeService.debts("OVERDUE", null)).containsExactly(overdueRow);
        assertThat(feeService.debts("BY_PERIOD", "2026-11")).containsExactly(recentRow);
    }

    @Test
    @DisplayName("US-007: Lọc bảng khoản phải thu theo phòng, loại phí và trạng thái")
    void assessments_filtersByRoomTypeAndStatus() {
        Apartment a1 = apartment(1L, "A101", 1, "70.00");
        Apartment a2 = apartment(2L, "B202", 2, "80.00");
        FeeAssessment f1 = assessment(a1, serviceType, "2026-11", "350000.000", "0.000");       // UNPAID
        FeeAssessment f2 = assessment(a1, mgmtType, "2026-11", "490000.000", "200000.000");     // PARTIAL
        FeeAssessment f3 = assessment(a2, serviceType, "2026-11", "400000.000", "400000.000");  // PAID

        when(assessments.findByPeriodOrderByApartmentCodeAscFeeTypeIdAsc("2026-11"))
                .thenReturn(List.of(f1, f2, f3));

        assertThat(feeService.assessments("2026-11", "a101", null, "ALL")).containsExactly(f1, f2);
        assertThat(feeService.assessments("2026-11", null, 2L, "PARTIAL")).containsExactly(f2);
        assertThat(feeService.assessments("2026-11", null, null, "PAID")).containsExactly(f3);
    }

    // ==================== FR-026 & NFR-012: Xuất Excel công nợ ====================

    @Test
    @DisplayName("FR-026 + NFR-012: Xuất file Excel .xlsx công nợ có ngày dd/MM/yyyy và dòng tổng cộng")
    void excelExporter_generatesValidXlsxWithVnDate() throws Exception {
        DebtExcelExporter exporter = new DebtExcelExporter();
        String overduePeriod = YearMonth.now().minusMonths(5).toString();
        List<DebtRow> rows = List.of(
                new DebtRow("101", 5L, new BigDecimal("1500000.500"), overduePeriod),
                new DebtRow("102", 1L, new BigDecimal("250000.000"), YearMonth.now().toString())
        );

        byte[] bytes = exporter.export(rows, "Tất cả căn hộ còn nợ", LocalDate.of(2026, 12, 23));
        assertThat(bytes).isNotEmpty();

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheet("CongNo");
            assertThat(sheet).isNotNull();
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).contains("23/12/2026");
            assertThat(sheet.getRow(4).getCell(1).getStringCellValue()).isEqualTo("101");
            assertThat(sheet.getRow(4).getCell(5).getStringCellValue()).isEqualTo("Nợ quá 3 tháng");
            assertThat(sheet.getRow(6).getCell(4).getNumericCellValue()).isEqualTo(1750000.5);
        }
    }

    private Apartment apartment(Long id, String code, int floor, String area) {
        Apartment a = new Apartment(code, floor, new BigDecimal(area));
        a.setId(id);
        return a;
    }

    private FeeAssessment assessment(Apartment a, FeeType t, String period, String amount, String paid) {
        FeeAssessment f = new FeeAssessment();
        f.setApartment(a);
        f.setFeeType(t);
        f.setPeriod(period);
        f.setAmount(new BigDecimal(amount));
        f.setPaidAmount(new BigDecimal(paid));
        return f;
    }
}
