package com.bluemoon.payment;

import com.bluemoon.apartment.Apartment;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một lần nộp tiền của một căn hộ; có thể được phân bổ vào nhiều khoản (PaymentAllocation). */
@Entity
@Table(name = "payment")
@Getter @Setter @NoArgsConstructor
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Apartment apartment;
    @Column(nullable = false, precision = 18, scale = 3)
    private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private PaymentMethod method;
    @Column(nullable = false, length = 50)
    private String createdBy;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}