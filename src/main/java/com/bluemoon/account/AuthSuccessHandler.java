package com.bluemoon.account;

import com.bluemoon.account.AccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Đăng nhập xong: tài khoản mới phải đổi mật khẩu trước. */
@Component
@RequiredArgsConstructor
public class AuthSuccessHandler implements AuthenticationSuccessHandler {
    private final AccountRepository accounts;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest req, HttpServletResponse res, Authentication auth)
            throws IOException {
        boolean must = accounts.findByUsername(auth.getName()).map(Account::isMustChangePassword).orElse(false);
        res.sendRedirect(req.getContextPath() + (must ? "/account/password" : "/"));
    }
}
