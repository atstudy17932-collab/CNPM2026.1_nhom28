package com.bluemoon.account;

import com.bluemoon.account.AccountRepository;
import com.bluemoon.account.Role;
import com.bluemoon.account.dto.ChangePasswordForm;
import com.bluemoon.account.dto.CreateAccountForm;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** NGƯỜI 1. Tài khoản, đổi mật khẩu, khóa/mở khóa (UC-01, UC-02, UC-03). */
@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional(readOnly = true)
    public List<Account> findAll() {
        return accounts.findAll(Sort.by("id"));
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void create(CreateAccountForm f) {
        validatePassword(f.getPassword());
        String username = f.getUsername().trim();
        if (accounts.existsByUsername(username)) throw new BusinessException("Tên đăng nhập đã tồn tại.");
        Account a = new Account();
        a.setUsername(username);
        a.setFullName(f.getFullName().trim());
        a.setRole(f.getRole());
        a.setPasswordHash(encoder.encode(f.getPassword()));
        a.setMustChangePassword(true);
        accounts.save(a);
        audit.log("ACCOUNT_CREATE", username);
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void setLocked(Long id, boolean locked) {
        Account a = accounts.findById(id).orElseThrow(() -> new BusinessException("Không tìm thấy tài khoản."));
        if (locked && a.getRole() == Role.CHAIR && accounts.countByRoleAndStatus(Role.CHAIR, AccountStatus.ACTIVE) <= 1)
            throw new BusinessException("Không thể khóa tài khoản Trưởng BQT cuối cùng.");
        a.setStatus(locked ? AccountStatus.LOCKED : AccountStatus.ACTIVE);
        a.setFailedAttempts(0);
        a.setLockedUntil(null);
        audit.log(locked ? "ACCOUNT_LOCK" : "ACCOUNT_UNLOCK", a.getUsername());
    }

    @Transactional
    public void changePassword(String username, ChangePasswordForm f) {
        Account a = accounts.findByUsername(username).orElseThrow(() -> new BusinessException("Không tìm thấy tài khoản."));
        if (f.getOldPassword() == null || !encoder.matches(f.getOldPassword(), a.getPasswordHash()))
            throw new BusinessException("Mật khẩu hiện tại không đúng.");
        validatePassword(f.getNewPassword());
        if (!f.getNewPassword().equals(f.getConfirm())) throw new BusinessException("Xác nhận mật khẩu không trùng khớp.");
        a.setPasswordHash(encoder.encode(f.getNewPassword()));
        a.setMustChangePassword(false);
        audit.log("PASSWORD_CHANGE", username);
    }

    /** Sai mật khẩu 5 lần thì khóa 15 phút (NFR-004). Được gọi từ LoginAttemptListener. */
    @Transactional
    public void recordFailure(String username) {
        accounts.findByUsername(username).ifPresent(a -> {
            int n = a.getFailedAttempts() + 1;
            if (n >= 5) {
                a.setFailedAttempts(0);
                a.setLockedUntil(LocalDateTime.now().plusMinutes(15));
                audit.log(username, "LOCK_15M", "Sai mật khẩu 5 lần");
            } else {
                a.setFailedAttempts(n);
            }
        });
    }

    @Transactional
    public void recordSuccess(String username) {
        accounts.findByUsername(username).ifPresent(a -> {
            a.setFailedAttempts(0);
            a.setLockedUntil(null);
            audit.log(username, "LOGIN", "");
        });
    }

    public static void validatePassword(String pw) {
        if (pw == null || pw.length() < 8 || !pw.matches(".*[A-Za-z].*") || !pw.matches(".*\\d.*"))
            throw new BusinessException("Mật khẩu cần ít nhất 8 ký tự, gồm cả chữ và số.");
    }
}
