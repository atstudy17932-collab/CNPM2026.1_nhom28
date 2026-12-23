package com.bluemoon.account;

import com.bluemoon.account.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "account")
@Getter @Setter @NoArgsConstructor
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 50)
    private String username;
    @Column(nullable = false, length = 100)
    private String passwordHash;
    @Column(nullable = false, length = 100)
    private String fullName;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Role role;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private AccountStatus status = AccountStatus.ACTIVE;
    private boolean mustChangePassword = true;
    private int failedAttempts;
    private LocalDateTime lockedUntil;
    private LocalDateTime createdAt = LocalDateTime.now();
}
