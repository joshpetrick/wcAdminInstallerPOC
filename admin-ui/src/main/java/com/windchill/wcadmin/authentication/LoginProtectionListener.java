package com.windchill.wcadmin.authentication;

import java.time.*;

import com.windchill.wcadmin.audit.AuditService;
import com.windchill.wcadmin.user.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LoginProtectionListener {
    final UserRepository users;
    final AuditService audit;
    @Value("${wcadmin.login.threshold:5}") int threshold;
    @Value("${wcadmin.login.lockout:15m}") Duration lockout;

    LoginProtectionListener(UserRepository u, AuditService a) {
        users = u;
        audit = a;
    }

    @EventListener
    @Transactional
    public void failed(AbstractAuthenticationFailureEvent e) {
        String n = normalize(e.getAuthentication().getName());
        users.findByUsername(n).ifPresent(u -> {
            u.failedAttempts++;
            if (u.failedAttempts >= threshold && !(u.admin() && users.activeAdmins() <= 1)) {
                u.lockedUntil = Instant.now().plus(lockout);
                u.failedAttempts = 0;
            }
        });
        audit.record("LOGIN_FAILED", "USER", n, "FAILURE", "Invalid login attempt");
    }

    @EventListener
    @Transactional
    public void success(AuthenticationSuccessEvent e) {
        String n = normalize(e.getAuthentication().getName());
        users.findByUsername(n).ifPresent(u -> {
            u.failedAttempts = 0;
            u.lockedUntil = null;
            u.lastLoginAt = Instant.now();
        });
        audit.record("LOGIN_SUCCEEDED", "USER", n, "SUCCESS", "User signed in");
    }

    String normalize(String n) {
        return n == null ? "" : n.trim().toLowerCase();
    }
}
