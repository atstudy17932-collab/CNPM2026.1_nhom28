package com.bluemoon.fund;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FundCampaignTest {

    @Test
    void campaignIsNotOpenBeforeStartDate() {
        FundCampaign campaign = new FundCampaign(
                "Quỹ sửa thang máy", "Đóng góp tự nguyện",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertFalse(campaign.isOpenOn(LocalDate.of(2026, 11, 30)));
    }

    @Test
    void campaignIsOpenOnStartDate() {
        FundCampaign campaign = new FundCampaign(
                "Quỹ sửa thang máy", null,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertTrue(campaign.isOpenOn(LocalDate.of(2026, 12, 1)));
    }

    @Test
    void campaignIsOpenBetweenStartAndEndDates() {
        FundCampaign campaign = new FundCampaign(
                "Quỹ sửa thang máy", null,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertTrue(campaign.isOpenOn(LocalDate.of(2026, 12, 15)));
    }

    @Test
    void campaignIsOpenOnEndDate() {
        FundCampaign campaign = new FundCampaign(
                "Quỹ sửa thang máy", null,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertTrue(campaign.isOpenOn(LocalDate.of(2026, 12, 31)));
    }

    @Test
    void campaignIsNotOpenAfterEndDate() {
        FundCampaign campaign = new FundCampaign(
                "Quỹ sửa thang máy", null,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertFalse(campaign.isOpenOn(LocalDate.of(2027, 1, 1)));
    }
}
