package com.windchill.wcadmin.audit;

import java.time.Instant;

import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditRepository repo;

    public AuditService(AuditRepository r) {
        repo = r;
    }

    public void record(String action, String type, String id, String outcome, String summary) {
        var e = new AuditEvent();
        e.occurredAt = Instant.now();
        e.actorUsernameSnapshot = SecurityContextHolder.getContext().getAuthentication() == null
            ? "anonymous"
            : SecurityContextHolder.getContext().getAuthentication().getName();
        e.action = action;
        e.targetType = type;
        e.targetIdentifier = id;
        e.outcome = outcome;
        e.summary = safe(summary);
        e.correlationId = MDC.get("correlationId");
        repo.save(e);
    }

    private String truncate(String s) {
        return s.substring(0, Math.min(1000, s.length()));
    }

    private String safe(String s) {
        return s == null ? null : truncate(s.replaceAll("[\\r\\n\\t]", " "));
    }
}
