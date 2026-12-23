package com.bluemoon.fund;

import com.bluemoon.apartment.ApartmentService;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import com.bluemoon.fund.dto.FundForm;
import com.bluemoon.payment.ReceiptIssuer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FundServiceTest {

    @Mock
    private FundCampaignRepository campaigns;

    @Mock
    private ApartmentService apartments;

    @Mock
    private ReceiptIssuer issuer;

    @Mock
    private AuditService audit;

    @Mock
    private JdbcTemplate jdbc;

    private FundService service;

    @BeforeEach
    void setUp() {
        service = new FundService(campaigns, apartments, issuer, audit, jdbc);
    }

    @Test
    void createSavesCampaignWithTrimmedNameAndWritesAuditLog() {
        FundForm form = mock(FundForm.class);
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        when(form.getName()).thenReturn("  Quỹ sửa thang máy  ");
        when(form.getDescription()).thenReturn("Đóng góp tự nguyện");
        when(form.getStartDate()).thenReturn(start);
        when(form.getEndDate()).thenReturn(end);

        service.create(form);

        ArgumentCaptor<FundCampaign> campaignCaptor =
                ArgumentCaptor.forClass(FundCampaign.class);
        verify(campaigns).save(campaignCaptor.capture());

        FundCampaign saved = campaignCaptor.getValue();
        assertEquals("Quỹ sửa thang máy", saved.getName());
        assertEquals("Đóng góp tự nguyện", saved.getDescription());
        assertEquals(start, saved.getStartDate());
        assertEquals(end, saved.getEndDate());

        verify(audit).log("CAMPAIGN_CREATE", "Quỹ sửa thang máy");
    }

    @Test
    void createRejectsEndDateBeforeStartDate() {
        FundForm form = mock(FundForm.class);
        when(form.getStartDate()).thenReturn(LocalDate.of(2026, 12, 20));
        when(form.getEndDate()).thenReturn(LocalDate.of(2026, 12, 19));

        assertThrows(BusinessException.class, () -> service.create(form));

        verifyNoInteractions(campaigns, audit);
    }

    @Test
    void contributeRejectsNullAmount() {
        assertThrows(BusinessException.class,
                () -> service.contribute(1L, 10L, null, null));

        verifyNoInteractions(campaigns, apartments, issuer, audit);
    }

    @Test
    void contributeRejectsZeroAmount() {
        assertThrows(BusinessException.class,
                () -> service.contribute(1L, 10L, BigDecimal.ZERO, null));

        verifyNoInteractions(campaigns, apartments, issuer, audit);
    }

    @Test
    void contributeRejectsNegativeAmount() {
        assertThrows(BusinessException.class,
                () -> service.contribute(1L, 10L, new BigDecimal("-10000"), null));

        verifyNoInteractions(campaigns, apartments, issuer, audit);
    }

    @Test
    void contributeRejectsUnknownCampaign() {
        when(campaigns.findById(99L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> service.contribute(99L, 10L, new BigDecimal("50000"), null));

        verify(campaigns).findById(99L);
        verifyNoInteractions(apartments, issuer, audit);
    }

    @Test
    void contributeRejectsCampaignThatHasAlreadyClosed() {
        FundCampaign closedCampaign = new FundCampaign(
                "Quỹ sửa thang máy", null,
                LocalDate.now().minusDays(10), LocalDate.now().minusDays(1));
        when(campaigns.findById(1L)).thenReturn(Optional.of(closedCampaign));

        assertThrows(BusinessException.class,
                () -> service.contribute(1L, 10L, new BigDecimal("50000"), null));

        verify(campaigns).findById(1L);
        verifyNoInteractions(apartments, issuer, audit);
    }
}
