package com.bluemoon.account;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** Spring Security lấy người dùng từ bảng account. Vai trò CHAIR → ROLE_CHAIR. */
@Service
@RequiredArgsConstructor
public class AccountUserDetailsService implements UserDetailsService {
    private final AccountRepository accounts;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Account a = accounts.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản"));
        boolean tempLocked = a.getLockedUntil() != null && a.getLockedUntil().isAfter(LocalDateTime.now());
        return User.withUsername(a.getUsername())
                .password(a.getPasswordHash())
                .roles(a.getRole().name())
                .disabled(a.getStatus() == AccountStatus.LOCKED)
                .accountLocked(tempLocked)
                .build();
    }
}
