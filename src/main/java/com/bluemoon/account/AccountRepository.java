package com.bluemoon.account;

import com.bluemoon.account.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);
    boolean existsByUsername(String username);
    long countByRoleAndStatus(Role role, AccountStatus status);
}
