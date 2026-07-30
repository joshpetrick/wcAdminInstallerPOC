package com.windchill.wcadmin.user;

import jakarta.validation.constraints.*;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class UserController {
    final UserRepository repo;
    final UserService service;

    UserController(UserRepository r, UserService s) {
        repo = r;
        service = s;
    }

    @GetMapping("/users")
    String users(Model m) {
        m.addAttribute("users", repo.findAll());
        return "users/list";
    }

    @PostMapping("/users/{id}/enabled")
    String enabled(@PathVariable long id, @RequestParam boolean value) {
        service.setEnabled(id, value);
        return "redirect:/users";
    }

    @PostMapping("/users/{id}/admin")
    String admin(@PathVariable long id, @RequestParam boolean value) {
        service.setAdmin(id, value);
        return "redirect:/users";
    }

    @GetMapping("/account/password")
    String password() {
        return "account/password";
    }

    @PostMapping("/account/password")
    String password(
        Authentication a, @RequestParam String currentPassword, @RequestParam String newPassword) {
        service.changePassword(a.getName(), currentPassword, newPassword);
        return "redirect:/?passwordChanged";
    }
}
