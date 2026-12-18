package com.bluemoon.apartment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "resident")
@Getter @Setter @NoArgsConstructor
public class Resident {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Apartment apartment;
    @Column(nullable = false, length = 100)
    private String fullName;
    @Column(unique = true, length = 20)
    private String idNumber;
    @Column(length = 20)
    private String phone;
    @Column(length = 50)
    private String relation;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ResidenceStatus status = ResidenceStatus.PERMANENT;
    @Column(length = 255)
    private String avatarUrl;
}
