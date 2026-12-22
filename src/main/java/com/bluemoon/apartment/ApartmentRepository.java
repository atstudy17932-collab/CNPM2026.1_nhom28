package com.bluemoon.apartment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Bản tối giản phục vụ chạy độc lập nhánh fee (đồng bộ chữ ký với Người 2).
 * Khi gộp nhánh Người 2 sẽ dùng bản đầy đủ của Người 2.
 */
public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    boolean existsByCode(String code);

    Optional<Apartment> findByCodeIgnoreCase(String code);

    List<Apartment> findByActiveTrueOrderByCode();
}
