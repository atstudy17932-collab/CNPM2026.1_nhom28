package com.bluemoon.account;

import com.bluemoon.account.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/** Lắng nghe sự kiện đăng nhập của Spring Security để đếm số lần sai. */
@Component
@RequiredArgsConstructor
public class LoginAttemptListener {
    private final AccountService accounts;

    @EventListener
    public void onFailure(AuthenticationFailureBadCredentialsEvent e) {
        accounts.recordFailure(e.getAuthentication().getName());
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent e) {
        accounts.recordSuccess(e.getAuthentication().getName());
    }
}
