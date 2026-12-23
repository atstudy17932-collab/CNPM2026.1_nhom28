package com.bluemoon.report;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private JdbcTemplate jdbc;

    private ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(jdbc);
    }

    @Test
    void feeRevenueByMonthReturnsRowsFromDatabase() {
        List<Map<String, Object>> expected = List.of(
                Map.of("ym", "2026-12", "fee_name", "Phí dịch vụ",
                        "receipts", 12L, "total", 1200000)
        );
        when(jdbc.queryForList(anyString())).thenReturn(expected);

        List<Map<String, Object>> actual = service.feeRevenueByMonth();

        assertSame(expected, actual);
        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForList(sqlCaptor.capture());
        assertTrue(sqlCaptor.getValue().contains("WHERE r.status = 'ISSUED'"));
    }

    @Test
    void receivableByPeriodReturnsRowsFromDatabase() {
        List<Map<String, Object>> expected = List.of(
                Map.of("period", "2026-12", "receivable", 500000,
                        "paid", 300000, "debt", 200000)
        );
        when(jdbc.queryForList(anyString())).thenReturn(expected);

        List<Map<String, Object>> actual = service.receivableByPeriod();

        assertSame(expected, actual);
        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForList(sqlCaptor.capture());
        assertTrue(sqlCaptor.getValue().contains("SUM(amount - paid_amount) AS debt"));
        assertTrue(sqlCaptor.getValue().contains("GROUP BY period"));
    }

    @Test
    void contributionsByCampaignExcludesCancelledReceiptsInJoinCondition() {
        List<Map<String, Object>> expected = List.of(
                Map.of("name", "Quỹ sửa thang máy", "total", 500000,
                        "households", 3L, "cnt", 3L)
        );
        when(jdbc.queryForList(anyString())).thenReturn(expected);

        List<Map<String, Object>> actual = service.contributionsByCampaign();

        assertSame(expected, actual);
        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForList(sqlCaptor.capture());
        String sql = sqlCaptor.getValue();
        assertTrue(sql.contains("r.status = 'ISSUED'"));
        assertTrue(sql.contains("COUNT(DISTINCT CASE WHEN r.id IS NOT NULL THEN p.apartment_id END)"));
        assertTrue(sql.contains("COUNT(r.id) AS cnt"));
    }
}
