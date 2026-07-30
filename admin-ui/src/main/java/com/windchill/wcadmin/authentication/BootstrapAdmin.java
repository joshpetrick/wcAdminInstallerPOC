package com.windchill.wcadmin.authentication;

import com.windchill.wcadmin.user.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BootstrapAdmin implements CommandLineRunner {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    @Value("${wcadmin.bootstrap.username}") String username;
    @Value("${wcadmin.bootstrap.password}") String password;

    BootstrapAdmin(UserRepository u, RoleRepository r, PasswordEncoder e) {
        users = u;
        roles = r;
        encoder = e;
    }

    @Transactional
    public void run(String... x) {
        var admin =
            roles.findByName("ROLE_ADMIN").orElseGet(() -> roles.save(new Role("ROLE_ADMIN")));
        roles.findByName("ROLE_USER").orElseGet(() -> roles.save(new Role("ROLE_USER")));
        String n = username.trim().toLowerCase();
        if (users.findByUsername(n).isEmpty()) {
            var u = new AppUser();
            u.username = n;
            u.displayName = "Foundation Administrator";
            u.passwordHash = encoder.encode(password);
            u.mustChangePassword = true;
            u.defaultPasswordActive = password.equals("wcadmin");
            u.createdBy = "bootstrap";
            u.updatedBy = "bootstrap";
            u.roles.add(admin);
            users.save(u);
        }
    }
}
