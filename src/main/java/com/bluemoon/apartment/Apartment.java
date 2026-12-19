package com.bluemoon.apartment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "apartment")
@Getter @Setter @NoArgsConstructor
public class Apartment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String code;
    @Column(nullable = false)
    private Integer floorNo;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal area;
    @Column(nullable = false)
    private boolean active = true;
    @Column(length = 255)
    private String avatarUrl;
    @Column(name = "resident_count")
    private Integer residentCount = 0;

    public Apartment(String code, Integer floorNo, BigDecimal area) {
        this.code = code;
        this.floorNo = floorNo;
        this.area = area;
    }

    public int getSafeResidentCount() {
        return residentCount == null ? 0 : Math.max(0, residentCount);
    }

    public void incrementResidentCount() {
        this.residentCount = getSafeResidentCount() + 1;
    }

    public void decrementResidentCount() {
        this.residentCount = Math.max(0, getSafeResidentCount() - 1);
    }
}
