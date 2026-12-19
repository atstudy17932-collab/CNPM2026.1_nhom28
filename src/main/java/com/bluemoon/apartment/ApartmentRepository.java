package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ApartmentRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    boolean existsByCode(String code);
    Optional<Apartment> findByCodeIgnoreCase(String code);

    List<Apartment> findByActiveTrueOrderByCode();

    @Query("select new com.bluemoon.apartment.dto.ApartmentRow(a.id, a.code, a.floorNo, a.area, o.ownerName, o.phone, o.idNumber, a.avatarUrl, coalesce(a.residentCount, 0)) "
            + "from Apartment a left join ApartmentOwner o on o.apartment = a and o.toDate is null "
            + "where lower(a.code) like lower(concat('%', :q, '%')) or lower(o.ownerName) like lower(concat('%', :q, '%')) "
            + "order by a.floorNo, a.code")
    List<ApartmentRow> search(@Param("q") String q);
}
