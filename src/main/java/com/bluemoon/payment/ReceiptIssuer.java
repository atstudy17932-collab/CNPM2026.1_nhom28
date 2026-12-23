package com.bluemoon.payment;

import com.bluemoon.apartment.Apartment;
import com.bluemoon.fee.FeeAssessment;
import com.bluemoon.fund.FundCampaign;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * NGƯỜI 4. Tạo payment, payment_allocation và receipt. Dùng chung cho thu phí (Người 4)
 * và ghi nhận đóng góp (Người 5). Luôn gọi bên trong một @Transactional của service gọi nó.
 */
@Service
@RequiredArgsConstructor
public class ReceiptIssuer {
    private final PaymentRepository payments;
    private final PaymentAllocationRepository allocations;
    private final ReceiptRepository receipts;

    @Transactional
    public Payment createPayment(Apartment apartment, BigDecimal total, PaymentMethod method) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        Payment p = new Payment();
        p.setApartment(apartment);
        p.setTotalAmount(total);
        p.setMethod(method);
        p.setCreatedBy(a == null ? "system" : a.getName());
        return payments.save(p);
    }

    /** Thêm một dòng phân bổ (assessment hoặc campaign, cái còn lại là null) và trả về phiếu thu. */
    @Transactional
    public Receipt addAllocation(Payment payment, FeeAssessment assessment, FundCampaign campaign, BigDecimal amount) {
        PaymentAllocation al = new PaymentAllocation();
        al.setPayment(payment);
        al.setAssessment(assessment);
        al.setCampaign(campaign);
        al.setAmount(amount);
        allocations.save(al);
        Receipt r = new Receipt();
        r.setAllocation(al);
        r.setReceiptNo(String.format("PT%08d", al.getId()));
        return receipts.save(r);
    }
}