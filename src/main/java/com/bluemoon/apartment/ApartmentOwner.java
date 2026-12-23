package com.bluemoon.apartment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Chủ hộ. toDate = null nghĩa là chủ hộ hiện tại; đổi chủ thì đóng bản ghi cũ để giữ lịch sử. */
@Entity
@Table(name = "apartment_owner")
@Getter @Setter @NoArgsConstructor
public class ApartmentOwner {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Apartment apartment;
    @Column(nullable = false, length = 100)
    private String ownerName;
    @Column(length = 20)
    private String phone;
    @Column(length = 20)
    private String idNumber;
    @Column(nullable = false)
    private LocalDate fromDate;
    private LocalDate toDate;

    public ApartmentOwner(Apartment apartment, String ownerName, String phone, LocalDate fromDate) {
        this(apartment, ownerName, phone, null, fromDate);
    }

    public ApartmentOwner(Apartment apartment, String ownerName, String phone, String idNumber, LocalDate fromDate) {
        this.apartment = apartment;
        this.ownerName = ownerName;
        this.phone = phone;
        this.idNumber = idNumber;
        this.fromDate = fromDate;
    }
}
