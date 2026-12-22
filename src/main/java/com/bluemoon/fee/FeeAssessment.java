package com.bluemoon.fee;

import com.bluemoon.apartment.Apartment;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Khoản phải thu của một căn hộ, một loại phí, một kỳ. Cột paidAmount do module Thu tiền (Người 4) cập nhật. */
@Entity
@Table(name = "fee_assessment", uniqueConstraints = @UniqueConstraint(columnNames = {"apartment_id", "fee_type_id", "period"}))
@Getter @Setter @NoArgsConstructor
public class FeeAssessment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Apartment apartment;
    @ManyToOne(optional = false)
    private FeeType feeType;
    @Column(nullable = false, length = 7)
    private String period;
    @Column(nullable = false, precision = 18, scale = 3)
    private BigDecimal amount;
    @Column(nullable = false, precision = 18, scale = 3)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    public BigDecimal getRemaining() {
        return amount.subtract(paidAmount);
    }

    public String getStatusLabel() {
        if (paidAmount.compareTo(amount) >= 0) return "Đã nộp";
        return paidAmount.signum() > 0 ? "Nộp một phần" : "Chưa nộp";
    }
}
