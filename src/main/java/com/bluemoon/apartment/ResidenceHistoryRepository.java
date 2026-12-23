package com.bluemoon.apartment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResidenceHistoryRepository extends JpaRepository<ResidenceHistory, Long> {
    List<ResidenceHistory> findByResidentIdOrderByFromDateDescIdDesc(Long residentId);
    List<ResidenceHistory> findByResidentIdAndToDateIsNull(Long residentId);
    void deleteByResidentId(Long residentId);
}
