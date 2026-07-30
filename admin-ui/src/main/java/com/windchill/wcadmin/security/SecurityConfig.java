package com.windchill.wcadmin.security;

import com.windchill.wcadmin.user.UserRepository;

import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    UserDetailsService users(UserRepository repo) {
        return name -> {
            var u = repo.findByUsername(name.trim().toLowerCase())
                        .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
            return User.withUsername(u.username)
                .password(u.passwordHash)
                .disabled(!u.enabled)
                .accountLocked(u.accountLocked
                    || (u.lockedUntil != null && u.lockedUntil.isAfter(java.time.Instant.now())))
                .authorities(u.roles.stream().map(r -> r.name).toArray(String[] ::new))
                .build();
        };
    }

    @Bean
    SecurityFilterChain filter(HttpSecurity h) throws Exception {
        return h
            .authorizeHttpRequests(a
                -> a.requestMatchers("/login", "/css/**", "/error")
                    .permitAll()
                    .requestMatchers("/account/**")
                    .authenticated()
                    .anyRequest()
                    .hasRole("ADMIN"))
            .formLogin(f
                -> f.loginPage("/login")
                    .failureUrl("/login?error")
                    .defaultSuccessUrl("/", true)
                    .permitAll())
            .logout(l
                -> l.logoutSuccessUrl("/login?logout")
                    .invalidateHttpSession(true)
                    .clearAuthentication(true)
                    .deleteCookies("WCFMSESSION"))
            .sessionManagement(s -> s.sessionFixation(x -> x.migrateSession()))
            .headers(x
                -> x.contentTypeOptions(c -> {})
                    .frameOptions(f -> f.deny())
                    .referrerPolicy(r
                        -> r.policy(org.springframework.security.web.header.writers
                                .ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                    .contentSecurityPolicy(c
                        -> c.policyDirectives(
                            "default-src 'self'; style-src 'self' 'unsafe-inline'; script-src "
                            + "'self'; img-src 'self' data:; object-src 'none'; frame-ancestors "
                            + "'none'")))
            .exceptionHandling(e -> e.accessDeniedPage("/403"))
            .build();
    }
}
