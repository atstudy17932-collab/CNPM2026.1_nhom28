package com.bluemoon.account;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Lần chạy đầu tiên: tạo 2 tài khoản mẫu. */
@Component
@Order(1)
@RequiredArgsConstructor
public class AccountSeeder implements CommandLineRunner {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;

    @Override
    public void run(String... args) {
        if (accounts.count() > 0) return;
        save("truongbqt", "Trưởng Ban quản trị", Role.CHAIR, "admin123");
        save("ketoan", "Kế toán BQT", Role.ACCOUNTANT, "ketoan123");
    }

    private void save(String username, String fullName, Role role, String password) {
        Account a = new Account();
        a.setUsername(username);
        a.setFullName(fullName);
        a.setRole(role);
        a.setPasswordHash(encoder.encode(password));
        a.setMustChangePassword(false);
        accounts.save(a);
    }
}
