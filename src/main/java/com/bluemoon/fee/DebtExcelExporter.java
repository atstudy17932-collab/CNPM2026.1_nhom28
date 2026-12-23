package com.bluemoon.fee;

import com.bluemoon.fee.dto.DebtRow;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * FR-026 & NFR-012: Xuất danh sách công nợ ra file Excel (.xlsx) bằng Apache POI,
 * định dạng ngày theo dd/MM/yyyy.
 */
@Component
public class DebtExcelExporter {
    public static final DateTimeFormatter DATE_VN = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] export(List<DebtRow> debts, String filterLabel, LocalDate exportDate) {
        LocalDate date = exportDate != null ? exportDate : LocalDate.now();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("CongNo");

            Font titleFont = wb.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            CellStyle titleStyle = wb.createCellStyle();
            titleStyle.setFont(titleFont);

            Font boldFont = wb.createFont();
            boldFont.setBold(true);

            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFont(boldFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            setThinBorder(headerStyle);

            DataFormat dataFormat = wb.createDataFormat();
            short moneyFormat = dataFormat.getFormat("#,##0.###");

            CellStyle textStyle = wb.createCellStyle();
            setThinBorder(textStyle);

            CellStyle moneyStyle = wb.createCellStyle();
            moneyStyle.setDataFormat(moneyFormat);
            setThinBorder(moneyStyle);

            Font overdueFont = wb.createFont();
            overdueFont.setBold(true);
            overdueFont.setColor(IndexedColors.DARK_RED.getIndex());

            CellStyle overdueTextStyle = wb.createCellStyle();
            overdueTextStyle.setFont(overdueFont);
            overdueTextStyle.setFillForegroundColor(IndexedColors.ROSE.getIndex());
            overdueTextStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            setThinBorder(overdueTextStyle);

            CellStyle overdueMoneyStyle = wb.createCellStyle();
            overdueMoneyStyle.setFont(overdueFont);
            overdueMoneyStyle.setFillForegroundColor(IndexedColors.ROSE.getIndex());
            overdueMoneyStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            overdueMoneyStyle.setDataFormat(moneyFormat);
            setThinBorder(overdueMoneyStyle);

            CellStyle totalStyle = wb.createCellStyle();
            totalStyle.setFont(boldFont);
            totalStyle.setDataFormat(moneyFormat);
            setThinBorder(totalStyle);

            CellStyle totalLabelStyle = wb.createCellStyle();
            totalLabelStyle.setFont(boldFont);
            setThinBorder(totalLabelStyle);

            // Tiêu đề & metadata
            Row r0 = sheet.createRow(0);
            Cell cTitle = r0.createCell(0);
            cTitle.setCellValue("DANH SÁCH CÔNG NỢ CHUNG CƯ BLUEMOON");
            cTitle.setCellStyle(titleStyle);

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("Ngày xuất: " + DATE_VN.format(date));
            r1.createCell(2).setCellValue("Bộ lọc: " + (filterLabel == null ? "Tất cả" : filterLabel));

            // Header bảng
            String[] headers = {"STT", "Căn hộ", "Số kỳ nợ", "Kỳ nợ cũ nhất", "Tổng nợ (VNĐ)", "Cảnh báo"};
            Row headerRow = sheet.createRow(3);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Dữ liệu
            int rowIdx = 4;
            BigDecimal grandTotal = BigDecimal.ZERO;
            int stt = 1;
            for (DebtRow d : debts) {
                Row row = sheet.createRow(rowIdx++);
                boolean overdue = d.overdue();
                CellStyle rowText = overdue ? overdueTextStyle : textStyle;
                CellStyle rowMoney = overdue ? overdueMoneyStyle : moneyStyle;

                Cell c0 = row.createCell(0);
                c0.setCellValue(stt++);
                c0.setCellStyle(rowText);

                Cell c1 = row.createCell(1);
                c1.setCellValue(d.code());
                c1.setCellStyle(rowText);

                Cell c2 = row.createCell(2);
                c2.setCellValue(d.periods() == null ? 0 : d.periods());
                c2.setCellStyle(rowText);

                Cell c3 = row.createCell(3);
                c3.setCellValue(d.oldestPeriod() == null ? "" : d.oldestPeriod());
                c3.setCellStyle(rowText);

                BigDecimal total = d.total() == null ? BigDecimal.ZERO : d.total();
                grandTotal = grandTotal.add(total);
                Cell c4 = row.createCell(4);
                c4.setCellValue(total.doubleValue());
                c4.setCellStyle(rowMoney);

                Cell c5 = row.createCell(5);
                c5.setCellValue(overdue ? "Nợ quá 3 tháng" : "Còn nợ");
                c5.setCellStyle(rowText);
            }

            // Hàng tổng cộng
            Row totalRow = sheet.createRow(rowIdx);
            for (int i = 0; i < 6; i++) {
                Cell cell = totalRow.createCell(i);
                cell.setCellStyle(i == 4 ? totalStyle : totalLabelStyle);
            }
            totalRow.getCell(1).setCellValue("Tổng cộng (" + debts.size() + " căn hộ)");
            totalRow.getCell(4).setCellValue(grandTotal.doubleValue());

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Không thể xuất file Excel công nợ.", e);
        }
    }

    private void setThinBorder(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }
}
