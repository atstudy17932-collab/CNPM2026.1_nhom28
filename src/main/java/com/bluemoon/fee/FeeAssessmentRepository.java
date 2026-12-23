package com.bluemoon.fee;

import com.bluemoon.fee.dto.DebtRow;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FeeAssessmentRepository extends JpaRepository<FeeAssessment, Long> {

    List<FeeAssessment> findByPeriodOrderByApartmentCodeAscFeeTypeIdAsc(String period);

    @Query("select distinct f.period from FeeAssessment f order by f.period desc")
    List<String> findPeriods();

    @Query("select f.apartment.id from FeeAssessment f where f.feeType.id = :feeTypeId and f.period = :period")
    List<Long> findApartmentIds(@Param("feeTypeId") Long feeTypeId, @Param("period") String period);

    @Query("select f from FeeAssessment f where f.apartment.id = :aid and f.amount > f.paidAmount order by f.period, f.feeType.id")
    List<FeeAssessment> findOpenDebts(@Param("aid") Long apartmentId);

    /** Khóa các dòng nợ khi thu tiền để hai người thu cùng lúc không ghi đè nhau. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FeeAssessment f where f.apartment.id = :aid and f.amount > f.paidAmount order by f.period, f.feeType.id")
    List<FeeAssessment> findOpenDebtsForUpdate(@Param("aid") Long apartmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FeeAssessment f where f.apartment.id = :aid and f.feeType.id = :tid and f.amount > f.paidAmount order by f.period")
    List<FeeAssessment> findOpenDebtsByTypeForUpdate(@Param("aid") Long apartmentId, @Param("tid") Long feeTypeId);

    @Query("select new com.bluemoon.fee.dto.DebtRow(a.code, count(distinct f.period), sum(f.amount - f.paidAmount), min(f.period)) "
            + "from FeeAssessment f join f.apartment a where f.amount > f.paidAmount "
            + "group by a.id, a.code order by sum(f.amount - f.paidAmount) desc")
    List<DebtRow> debtByApartment();

    @Query("select new com.bluemoon.fee.dto.DebtRow(a.code, count(distinct f.period), sum(f.amount - f.paidAmount), min(f.period)) "
            + "from FeeAssessment f join f.apartment a where f.amount > f.paidAmount and f.period = :period "
            + "group by a.id, a.code order by sum(f.amount - f.paidAmount) desc")
    List<DebtRow> debtByApartmentForPeriod(@Param("period") String period);

    List<FeeAssessment> findByApartmentIdAndPeriodOrderByFeeTypeIdAsc(Long apartmentId, String period);

    boolean existsByApartmentIdAndFeeTypeIdAndPeriod(Long apartmentId, Long feeTypeId, String period);
}
