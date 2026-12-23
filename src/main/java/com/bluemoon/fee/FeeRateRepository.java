package com.bluemoon.fee;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FeeRateRepository extends JpaRepository<FeeRate, Long> {
    List<FeeRate> findAllByOrderByEffectiveFromDescFeeTypeIdAsc();

    boolean existsByFeeTypeIdAndEffectiveFrom(Long feeTypeId, LocalDate effectiveFrom);

    Optional<FeeRate> findFirstByFeeTypeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
            Long feeTypeId, LocalDate date);
}
