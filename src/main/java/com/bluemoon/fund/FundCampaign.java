package com.bluemoon.fund;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Đợt quỹ đóng góp tự nguyện (không bắt buộc, không có định mức). */
@Entity
@Table(name = "fund_campaign")
@Getter @Setter @NoArgsConstructor
public class FundCampaign {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(length = 300)
    private String description;
    @Column(nullable = false)
    private LocalDate startDate;
    @Column(nullable = false)
    private LocalDate endDate;

    public FundCampaign(String name, String description, LocalDate startDate, LocalDate endDate) {
        this.name = name;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public boolean isOpenOn(LocalDate d) {
        return !d.isBefore(startDate) && !d.isAfter(endDate);
    }
}
