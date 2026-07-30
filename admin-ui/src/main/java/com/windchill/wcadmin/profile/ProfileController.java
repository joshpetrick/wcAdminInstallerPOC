package com.windchill.wcadmin.profile;

import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class ProfileController {
    final ProfileStore store;
    final ProfileDraftValidator draftValidator;

    ProfileController(ProfileStore s, ProfileDraftValidator draftValidator) {
        store = s;
        this.draftValidator = draftValidator;
    }

    @GetMapping("/profiles")
    String list(Model m) {
        m.addAttribute("profiles", store.findAll());
        return "profiles/list";
    }

    @GetMapping("/profiles/new")
    String create(Model m) {
        m.addAttribute("profile", new ProfileDraft());
        m.addAttribute("editing", false);
        return "profiles/form";
    }

    @PostMapping("/profiles")
    String create(@Valid @ModelAttribute("profile") ProfileDraft d, BindingResult b, Model m) {
        draftValidator.validate(d, b);
        if (b.hasErrors()) {
            m.addAttribute("editing", false);
            return "profiles/form";
        }
        store.create(d);
        return "redirect:/profiles";
    }

    @GetMapping("/profiles/{id}")
    String view(@PathVariable String id, Model m) {
        m.addAttribute("profile", store.findById(id).orElseThrow());
        return "profiles/detail";
    }

    @PostMapping("/profiles/{id}/duplicate")
    String duplicate(@PathVariable String id, @RequestParam String newProfileId) {
        store.duplicate(id, newProfileId);
        return "redirect:/profiles/" + newProfileId;
    }

    @PostMapping("/profiles/{id}/archive")
    String archive(@PathVariable String id) {
        store.archive(id);
        return "redirect:/profiles";
    }

    @GetMapping("/profiles/{id}/download")
    ResponseEntity<byte[]> download(@PathVariable String id) throws Exception {
        var p = store.findById(id).orElseThrow();
        byte[] body = new com.fasterxml.jackson.databind.ObjectMapper()
                          .writerWithDefaultPrettyPrinter()
                          .writeValueAsBytes(p.json());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(p.filename()).build().toString())
            .contentType(MediaType.APPLICATION_JSON)
            .body(body);
    }
}
