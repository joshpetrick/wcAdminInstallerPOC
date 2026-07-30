package com.windchill.wcadmin.audit;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "audit_event")
public class AuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Instant occurredAt;
    public Long actorUserId;
    public String actorUsernameSnapshot;
    public String action;
    public String targetType;
    public String targetIdentifier;
    public String outcome;
    public String correlationId;
    public String sourceAddress;
    public String summary;
}
