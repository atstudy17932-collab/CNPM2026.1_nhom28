package com.bluemoon.fund;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FundCampaignRepository extends JpaRepository<FundCampaign, Long> {
    List<FundCampaign> findAllByOrderByStartDateDesc();
}
