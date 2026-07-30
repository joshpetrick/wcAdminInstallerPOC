package com.windchill.wcadmin.audit;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepository extends JpaRepository<AuditEvent, Long> {
    Page<AuditEvent> findByActionContainingIgnoreCase(String q, Pageable p);
}
