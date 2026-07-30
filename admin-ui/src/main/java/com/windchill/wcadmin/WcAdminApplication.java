package com.windchill.wcadmin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@SpringBootApplication
@EnableScheduling
@EnableMethodSecurity
public class WcAdminApplication {
    public static void main(String[] args) {
        SpringApplication.run(WcAdminApplication.class, args);
    }
}
