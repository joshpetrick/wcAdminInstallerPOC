package com.windchill.wcadmin.settings;

import java.nio.file.*;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class SettingsController {
    final SettingsService service;

    SettingsController(SettingsService s) {
        service = s;
    }

    @GetMapping("/settings")
    String page(Model m) {
        m.addAttribute("foundationRoot", service.foundationRoot().orElse(""));
        m.addAttribute("profileRoot", service.profileRoot().orElse(""));
        return "settings/index";
    }

    @PostMapping("/settings")
    String save(@RequestParam String foundationRoot, @RequestParam String profileRoot) {
        service.save(foundationRoot, profileRoot);
        return "redirect:/settings?saved";
    }

    @PostMapping("/settings/test")
    String test(@RequestParam String path, Model m) {
        Path p = Path.of(path).toAbsolutePath().normalize();
        m.addAttribute("testResult",
            Files.isDirectory(p) && Files.isReadable(p) ? "Read access succeeded"
                                                        : "Path is unavailable or unreadable");
        m.addAttribute("foundationRoot", service.foundationRoot().orElse(""));
        m.addAttribute("profileRoot", service.profileRoot().orElse(""));
        return "settings/index";
    }
}
