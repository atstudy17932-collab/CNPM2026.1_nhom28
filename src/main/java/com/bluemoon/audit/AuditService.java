package com.bluemoon.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Ghi nhật ký thao tác (UC-14). Mọi service gọi audit.log(...) khi thay đổi dữ liệu. */
@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository repository;

    @Transactional
    public void log(String action, String detail) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        log(a == null ? "system" : a.getName(), action, detail);
    }

    @Transactional
    public void log(String username, String action, String detail) {
        AuditLog l = new AuditLog();
        l.setUsername(username);
        l.setAction(action);
        l.setDetail(detail);
        repository.save(l);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> latest() {
        return repository.findTop200ByOrderByIdDesc();
    }
}
