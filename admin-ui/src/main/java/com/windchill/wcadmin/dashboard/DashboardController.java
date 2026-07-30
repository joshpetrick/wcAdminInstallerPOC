package com.windchill.wcadmin.dashboard;

import com.windchill.wcadmin.audit.AuditRepository;
import com.windchill.wcadmin.foundation.FoundationRepository;
import com.windchill.wcadmin.profile.ProfileStore;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    final FoundationRepository foundations;
    final ProfileStore profiles;
    final AuditRepository audits;

    DashboardController(FoundationRepository f, ProfileStore p, AuditRepository a) {
        foundations = f;
        profiles = p;
        audits = a;
    }

    @GetMapping("/")
    String home(Model m) {
        var all = foundations.findAll();
        m.addAttribute("total", all.size());
        m.addAttribute("valid", all.stream().filter(x -> x.status.equals("VALID")).count());
        m.addAttribute("warning", all.stream().filter(x -> x.status.equals("WARNING")).count());
        m.addAttribute("invalid",
            all.stream()
                .filter(x -> !java.util.Set.of("VALID", "WARNING").contains(x.status))
                .count());
        m.addAttribute("profiles", profiles.findAll().size());
        m.addAttribute("audits", audits.findAll(PageRequest.of(0, 5)).getContent());
        return "dashboard";
    }
}
