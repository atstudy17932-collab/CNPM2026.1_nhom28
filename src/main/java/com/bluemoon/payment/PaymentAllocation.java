package com.bluemoon.payment;

import com.bluemoon.fee.FeeAssessment;
import com.bluemoon.fund.FundCampaign;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Một dòng phân bổ: trả cho một khoản phí bắt buộc (assessment) HOẶC một đợt quỹ (campaign). */
@Entity
@Table(name = "payment_allocation")
@Getter @Setter @NoArgsConstructor
public class PaymentAllocation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Payment payment;
    @ManyToOne
    private FeeAssessment assessment;
    @ManyToOne
    private FundCampaign campaign;
    @Column(nullable = false, precision = 18, scale = 3)
    private BigDecimal amount;
}