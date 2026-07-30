package com.windchill.wcadmin.user;

import com.windchill.wcadmin.audit.AuditService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    final UserRepository users;
    final RoleRepository roles;
    final PasswordEncoder encoder;
    final AuditService audit;

    UserService(UserRepository u, RoleRepository r, PasswordEncoder e, AuditService a) {
        users = u;
        roles = r;
        encoder = e;
        audit = a;
    }

    @Transactional
    public void setEnabled(long id, boolean value) {
        var u = users.findById(id).orElseThrow();
        protect(u, !value || u.accountLocked || !u.admin());
        u.enabled = value;
        audit.record("USER_STATUS_CHANGED", "USER", u.username, "SUCCESS",
            value ? "Account enabled" : "Account disabled");
    }

    @Transactional
    public void setAdmin(long id, boolean value) {
        var u = users.findById(id).orElseThrow();
        if (!value)
            protect(u, true);
        var role = roles.findByName("ROLE_ADMIN").orElseThrow();
        if (value)
            u.roles.add(role);
        else
            u.roles.remove(role);
        audit.record(
            "USER_ROLES_CHANGED", "USER", u.username, "SUCCESS", "Administrator role changed");
    }

    void protect(AppUser u, boolean reducing) {
        if (reducing && u.admin() && u.enabled && !u.accountLocked && users.activeAdmins() <= 1)
            throw new IllegalStateException(
                "The final active administrator cannot be disabled, locked, or demoted.");
    }

    @Transactional
    public void changePassword(String username, String current, String next) {
        var u = users.findByUsername(username).orElseThrow();
        if (!encoder.matches(current, u.passwordHash))
            throw new IllegalArgumentException("Current password is incorrect.");
        if (next.length() < 12)
            throw new IllegalArgumentException("New password must contain at least 12 characters.");
        u.passwordHash = encoder.encode(next);
        u.mustChangePassword = false;
        u.defaultPasswordActive = false;
        audit.record("PASSWORD_CHANGED", "USER", u.username, "SUCCESS", "Password changed");
    }
}
