package com.bluemoon.apartment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResidentRepository extends JpaRepository<Resident, Long> {
    boolean existsByIdNumber(String idNumber);
    boolean existsByIdNumberAndIdNot(String idNumber, Long id);
    boolean existsByResidentCode(String residentCode);
    Optional<Resident> findByResidentCode(String residentCode);
    Optional<Resident> findFirstByFullNameIgnoreCase(String fullName);
    boolean existsByApartmentIdAndFullNameIgnoreCase(Long apartmentId, String fullName);
    List<Resident> findByApartmentId(Long apartmentId);
    List<Resident> findByApartmentIdAndRelation(Long apartmentId, String relation);

    @Query("select r from Resident r where lower(r.fullName) like lower(concat('%', :q, '%')) "
            + "or r.idNumber like concat('%', :q, '%') or lower(r.apartment.code) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(r.residentCode, '')) like lower(concat('%', :q, '%')) "
            + "order by r.apartment.code, r.id")
    List<Resident> search(@Param("q") String q);
}
