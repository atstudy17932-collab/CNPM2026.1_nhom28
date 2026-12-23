package com.bluemoon.payment;

import com.bluemoon.apartment.Apartment;
import com.bluemoon.apartment.ApartmentService;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import com.bluemoon.fee.FeeAssessment;
import com.bluemoon.fee.FeeAssessmentRepository;
import com.bluemoon.payment.dto.CollectResult;
import com.bluemoon.payment.dto.PrintResult;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * NGƯỜI 4. Thu phí, in biên lai, hủy phiếu (UC-10, UC-11).
 * Mỗi lần thu chạy trong MỘT transaction: payment → allocation → receipt → cập nhật paidAmount.
 * Lỗi giữa chừng thì không lưu gì.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final FeeAssessmentRepository assessments;
    private final ReceiptRepository receipts;
    private final ReceiptIssuer issuer;
    private final ApartmentService apartments;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<FeeAssessment> openDebts(Long apartmentId) {
        return assessments.findOpenDebts(apartmentId);
    }

    @Transactional(readOnly = true)
    public List<Receipt> recent() {
        return receipts.findTop100ByOrderByIdDesc();
    }

    /** feeTypeId = null hoặc 0: thu cho tất cả loại phí. */
    @Transactional
    public CollectResult collect(Long apartmentId, Long feeTypeId, BigDecimal amount, PaymentMethod method) {
        if (apartmentId == null) throw new BusinessException("Chọn căn hộ.");
        if (amount == null || amount.signum() <= 0) throw new BusinessException("Số tiền phải lớn hơn 0.");
        Apartment apt = apartments.get(apartmentId);
        List<FeeAssessment> debts = (feeTypeId == null || feeTypeId == 0)
                ? assessments.findOpenDebtsForUpdate(apartmentId)
                : assessments.findOpenDebtsByTypeForUpdate(apartmentId, feeTypeId);
        List<Allocator.Debt> ds = debts.stream().map(d -> new Allocator.Debt(d.getId(), d.getRemaining())).toList();
        List<Allocator.Line> lines = Allocator.allocate(ds, amount);
        if (lines.isEmpty()) throw new BusinessException("Căn hộ không còn công nợ cho lựa chọn này.");

        Map<Long, FeeAssessment> byId = debts.stream().collect(Collectors.toMap(FeeAssessment::getId, Function.identity()));
        BigDecimal allocated = lines.stream().map(Allocator.Line::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        Payment payment = issuer.createPayment(apt, allocated, method);
        List<String> nos = new ArrayList<>();
        for (Allocator.Line l : lines) {
            FeeAssessment f = byId.get(l.assessmentId());
            f.setPaidAmount(f.getPaidAmount().add(l.amount()));
            nos.add(issuer.addAllocation(payment, f, null, l.amount()).getReceiptNo());
        }
        audit.log("PAYMENT", apt.getCode() + ": " + String.join(", ", nos));
        return new CollectResult(nos, allocated, amount.subtract(allocated));
    }

    /** Hủy phiếu: chỉ Trưởng BQT, bắt buộc có lý do. Công nợ được hoàn lại. */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void voidReceipt(String receiptNo, String reason) {
        if (reason == null || reason.isBlank()) throw new BusinessException("Bắt buộc nhập lý do hủy phiếu.");
        Receipt r = find(receiptNo);
        if (r.getStatus() == ReceiptStatus.VOID) throw new BusinessException("Phiếu thu này đã bị hủy trước đó.");
        r.setStatus(ReceiptStatus.VOID);
        r.setVoidReason(reason.trim());
        r.setVoidedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        r.setVoidedAt(LocalDateTime.now());
        FeeAssessment f = r.getAllocation().getAssessment();
        if (f != null) f.setPaidAmount(f.getPaidAmount().subtract(r.getAllocation().getAmount()));
        audit.log("RECEIPT_VOID", receiptNo + ": " + reason.trim());
    }

    /** In biên lai: từ lần in thứ hai trở đi là BẢN SAO. */
    @Transactional
    public PrintResult print(String receiptNo) {
        Receipt r = find(receiptNo);
        if (r.getStatus() == ReceiptStatus.VOID) throw new BusinessException("Phiếu đã hủy, không thể in.");
        boolean copy = r.getPrintCount() > 0;
        r.setPrintCount(r.getPrintCount() + 1);
        audit.log(copy ? "RECEIPT_REPRINT" : "RECEIPT_PRINT", receiptNo);
        return new PrintResult(r, copy);
    }

    private Receipt find(String receiptNo) {
        return receipts.findByReceiptNoForUpdate(receiptNo).orElseThrow(() -> new BusinessException("Không tìm thấy phiếu thu."));
    }
}