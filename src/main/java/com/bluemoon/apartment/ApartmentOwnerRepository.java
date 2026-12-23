package com.bluemoon.apartment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApartmentOwnerRepository extends JpaRepository<ApartmentOwner, Long> {
    List<ApartmentOwner> findByToDateIsNull();
    List<ApartmentOwner> findByApartmentIdAndToDateIsNull(Long apartmentId);
    List<ApartmentOwner> findByApartmentIdOrderByFromDateDescIdDesc(Long apartmentId);
}
