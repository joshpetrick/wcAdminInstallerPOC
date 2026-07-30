package com.windchill.wcadmin.shared;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class CorrelationIdFilter extends OncePerRequestFilter {
    protected void doFilterInternal(HttpServletRequest r, HttpServletResponse s, FilterChain c)
        throws ServletException, IOException {
        String id = UUID.randomUUID().toString();
        MDC.put("correlationId", id);
        s.setHeader("X-Correlation-ID", id);
        try {
            c.doFilter(r, s);
        } finally {
            MDC.remove("correlationId");
        }
    }
}
