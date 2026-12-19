package com.bluemoon.audit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
@Getter @Setter @NoArgsConstructor
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDateTime at = LocalDateTime.now();
    @Column(length = 50)
    private String username;
    @Column(nullable = false, length = 50)
    private String action;
    @Column(length = 500)
    private String detail;
}
