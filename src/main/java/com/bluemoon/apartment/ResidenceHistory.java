package com.bluemoon.apartment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "residence_history")
@Getter @Setter @NoArgsConstructor
public class ResidenceHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Resident resident;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ResidenceStatus status;
    @Column(nullable = false)
    private LocalDate fromDate;
    private LocalDate toDate;
    @Column(length = 500)
    private String note;
}
