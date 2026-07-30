package com.windchill.wcadmin.audit;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuditController {
    final AuditRepository repo;

    AuditController(AuditRepository r) {
        repo = r;
    }

    @GetMapping("/audit")
    String page(@RequestParam(defaultValue = "") String q,
        @RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("events",
            q.isBlank() ? repo.findAll(PageRequest.of(page, 25, Sort.by("occurredAt").descending()))
                        : repo.findByActionContainingIgnoreCase(q, PageRequest.of(page, 25)));
        m.addAttribute("q", q);
        return "audit/list";
    }
}
