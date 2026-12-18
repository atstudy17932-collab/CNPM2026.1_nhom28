package com.bluemoon.fund;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@Order(4)
@RequiredArgsConstructor
public class FundSeeder implements CommandLineRunner {
    private final FundCampaignRepository campaigns;

    @Override
    public void run(String... args) {
        if (campaigns.count() > 0) return;
        campaigns.save(new FundCampaign("Quỹ vì người nghèo", "Vận động cuối năm",
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31)));
    }
}
