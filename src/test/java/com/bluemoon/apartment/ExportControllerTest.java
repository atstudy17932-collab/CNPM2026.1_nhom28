package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ApartmentRow;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExportControllerTest {

    @Mock
    private ApartmentService apartmentService;

    @Mock
    private ResidentService residentService;

    @Mock
    private AvatarStorage avatarStorage;

    @Test
    void apartmentExportCsv_writesValidCsv() throws Exception {
        ApartmentController controller = new ApartmentController(apartmentService, avatarStorage);
        when(apartmentService.search("")).thenReturn(List.of(
                new ApartmentRow(1L, "P101", 1, new BigDecimal("80.50"), "Nguyễn Văn A", "0901234567", "001090000001", null, 3)
        ));

        MockHttpServletResponse resp = new MockHttpServletResponse();
        controller.exportCsv("", resp);

        assertEquals("text/csv; charset=UTF-8", resp.getContentType());
        assertTrue(resp.getHeader("Content-Disposition").contains("can_ho.csv"));
        String csv = new String(resp.getContentAsByteArray(), StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"Số căn hộ\",\"Tầng\",\"Diện tích (m2)\",\"Nhân khẩu\",\"Chủ hộ\",\"SĐT\",\"CCCD\""));
        assertTrue(csv.contains("\"P101\",\"1\",\"80.50\",\"3\",\"Nguyễn Văn A\",\"0901234567\",\"001090000001\""));
    }

    @Test
    void apartmentExportExcel_writesValidXlsx() throws Exception {
        ApartmentController controller = new ApartmentController(apartmentService, avatarStorage);
        when(apartmentService.search("")).thenReturn(List.of(
                new ApartmentRow(1L, "P101", 1, new BigDecimal("80.50"), "Nguyễn Văn A", "0901234567", "001090000001", null, 3)
        ));

        MockHttpServletResponse resp = new MockHttpServletResponse();
        controller.exportExcel("", resp);

        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", resp.getContentType());
        assertTrue(resp.getHeader("Content-Disposition").contains("can_ho.xlsx"));

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(resp.getContentAsByteArray()))) {
            Sheet sheet = wb.getSheet("Căn hộ");
            assertNotNull(sheet);
            Row header = sheet.getRow(0);
            assertEquals("Số căn hộ", header.getCell(0).getStringCellValue());
            assertEquals("Nhân khẩu", header.getCell(3).getStringCellValue());
            assertEquals("Chủ hộ", header.getCell(4).getStringCellValue());
            assertEquals("SĐT", header.getCell(5).getStringCellValue());
            assertEquals("CCCD", header.getCell(6).getStringCellValue());

            Row data = sheet.getRow(1);
            assertEquals("P101", data.getCell(0).getStringCellValue());
            assertEquals(1.0, data.getCell(1).getNumericCellValue());
            assertEquals(80.50, data.getCell(2).getNumericCellValue());
            assertEquals(3.0, data.getCell(3).getNumericCellValue());
            assertEquals("Nguyễn Văn A", data.getCell(4).getStringCellValue());
            assertEquals("0901234567", data.getCell(5).getStringCellValue());
            assertEquals("001090000001", data.getCell(6).getStringCellValue());
        }
    }

    @Test
    void residentExportCsv_writesValidCsv() throws Exception {
        ResidentController controller = new ResidentController(residentService, apartmentService, avatarStorage);
        Apartment apt = new Apartment("P101", 1, new BigDecimal("80.00"));
        Resident r = new Resident();
        r.setResidentCode("aB3x9K");
        r.setFullName("Trần Thị B");
        r.setApartment(apt);
        r.setRelation("Vợ");
        r.setIdNumber("001234567890");
        r.setStatus(ResidenceStatus.PERMANENT);

        when(residentService.search("")).thenReturn(List.of(r));

        MockHttpServletResponse resp = new MockHttpServletResponse();
        controller.export("", resp);

        assertEquals("text/csv; charset=UTF-8", resp.getContentType());
        assertTrue(resp.getHeader("Content-Disposition").contains("nhan_khau.csv"));
        String csv = new String(resp.getContentAsByteArray(), StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"Mã cư dân\",\"Họ tên\",\"Căn hộ\",\"Quan hệ\",\"CCCD\",\"Cư trú\""));
        assertTrue(csv.contains("\"aB3x9K\",\"Trần Thị B\",\"P101\",\"Vợ\",\"001234567890\",\"Thường trú\""));
    }

    @Test
    void residentExportExcel_writesValidXlsx() throws Exception {
        ResidentController controller = new ResidentController(residentService, apartmentService, avatarStorage);
        Apartment apt = new Apartment("P101", 1, new BigDecimal("80.00"));
        Resident r = new Resident();
        r.setResidentCode("Z9k2Lm");
        r.setFullName("Trần Thị B");
        r.setApartment(apt);
        r.setRelation("Vợ");
        r.setIdNumber("001234567890");
        r.setStatus(ResidenceStatus.TEMP_RESIDENT);

        when(residentService.search("")).thenReturn(List.of(r));

        MockHttpServletResponse resp = new MockHttpServletResponse();
        controller.exportExcel("", resp);

        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", resp.getContentType());
        assertTrue(resp.getHeader("Content-Disposition").contains("nhan_khau.xlsx"));

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(resp.getContentAsByteArray()))) {
            Sheet sheet = wb.getSheet("Nhân khẩu");
            assertNotNull(sheet);
            Row header = sheet.getRow(0);
            assertEquals("Mã cư dân", header.getCell(0).getStringCellValue());
            assertEquals("Họ tên", header.getCell(1).getStringCellValue());
            assertEquals("Cư trú", header.getCell(5).getStringCellValue());

            Row data = sheet.getRow(1);
            assertEquals("Z9k2Lm", data.getCell(0).getStringCellValue());
            assertEquals("Trần Thị B", data.getCell(1).getStringCellValue());
            assertEquals("P101", data.getCell(2).getStringCellValue());
            assertEquals("Vợ", data.getCell(3).getStringCellValue());
            assertEquals("001234567890", data.getCell(4).getStringCellValue());
            assertEquals("Tạm trú", data.getCell(5).getStringCellValue());
        }
    }
}
