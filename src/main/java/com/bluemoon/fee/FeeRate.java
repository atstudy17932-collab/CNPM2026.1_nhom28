package com.bluemoon.fee;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Đơn giá (đồng/m²/tháng) có hiệu lực từ một ngày. */
@Entity
@Table(name = "fee_rate")
@Getter @Setter @NoArgsConstructor
public class FeeRate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private FeeType feeType;
    @Column(nullable = false, precision = 18, scale = 3)
    private BigDecimal unitPrice;
    @Column(nullable = false)
    private LocalDate effectiveFrom;

    public FeeRate(FeeType feeType, BigDecimal unitPrice, LocalDate effectiveFrom) {
        this.feeType = feeType;
        this.unitPrice = unitPrice;
        this.effectiveFrom = effectiveFrom;
    }
}
