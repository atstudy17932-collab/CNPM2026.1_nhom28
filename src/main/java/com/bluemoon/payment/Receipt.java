package com.bluemoon.payment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Phiếu thu: mỗi dòng phân bổ có đúng một phiếu (mỗi kỳ, mỗi loại phí một phiếu). */
@Entity
@Table(name = "receipt")
@Getter @Setter @NoArgsConstructor
public class Receipt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String receiptNo;
    @OneToOne(optional = false)
    @JoinColumn(name = "allocation_id", nullable = false, unique = true)
    private PaymentAllocation allocation;
    @Column(nullable = false)
    private LocalDateTime issuedAt = LocalDateTime.now();
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ReceiptStatus status = ReceiptStatus.ISSUED;
    private int printCount;
    @Column(length = 300)
    private String voidReason;
    @Column(length = 50)
    private String voidedBy;
    private LocalDateTime voidedAt;

    // ---- các hàm tiện lợi cho giao diện (không phải cột trong DB) ----
    public String getApartmentCode() { return allocation.getPayment().getApartment().getCode(); }
    public BigDecimal getAmount() { return allocation.getAmount(); }
    public String getMethodLabel() { return allocation.getPayment().getMethod().getLabel(); }
    public String getCollector() { return allocation.getPayment().getCreatedBy(); }
    public String getDescription() {
        if (allocation.getAssessment() != null)
            return allocation.getAssessment().getFeeType().getName() + " kỳ " + allocation.getAssessment().getPeriod();
        return "Đóng góp: " + allocation.getCampaign().getName();
    }
}