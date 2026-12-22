package com.bluemoon.fee;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "fee_type")
@Getter @Setter @NoArgsConstructor
public class FeeType {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String code;
    @Column(nullable = false, length = 100)
    private String name;

    public FeeType(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
