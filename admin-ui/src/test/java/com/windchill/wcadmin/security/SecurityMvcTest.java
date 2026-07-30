package com.windchill.wcadmin.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityMvcTest {
    @Autowired MockMvc mvc;

    @Test
    void anonymousRedirected() throws Exception {
        mvc.perform(get("/foundations")).andExpect(status().is3xxRedirection());
    }

    @Test
    void userDeniedAdmin() throws Exception {
        mvc.perform(get("/settings").with(user("u").roles("USER")))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminAllowed() throws Exception {
        mvc.perform(get("/settings").with(user("a").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void profileCreationFormRendersForAdmin() throws Exception {
        mvc.perform(get("/profiles/new").with(user("a").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void invalidProfileShowsFieldErrorsOnTheForm() throws Exception {
        mvc.perform(post("/profiles")
                        .with(user("a").roles("ADMIN"))
                        .with(csrf())
                        .param("profileId", "Invalid ID")
                        .param("displayName", "Example foundation")
                        .param("windchillVersion", "13.1")
                        .param("artifactVersion", "0.1.0")
                        .param("osMajor", "8")
                        .param("minimumMinorVersion", "6")
                        .param("cpus", "6")
                        .param("memoryMb", "6144")
                        .param("diskGb", "250")
                        .param("javaMajor", "21")
                        .param("sqlMajor", "2022")
                        .param("maxMemoryMb", "4096"))
            .andExpect(status().isOk())
            .andExpect(view().name("profiles/form"))
            .andExpect(model().attributeHasFieldErrors("profile", "profileId", "windchillVersion",
                "osMajor", "sqlMajor", "memoryMb", "maxMemoryMb"));
    }

    @Test
    void csrfRequired() throws Exception {
        mvc.perform(post("/foundations/scan").with(user("a").roles("ADMIN")))
            .andExpect(status().isForbidden());
    }

    @Test
    void destructiveGetRejected() throws Exception {
        mvc.perform(get("/profiles/x/archive").with(user("a").roles("ADMIN")))
            .andExpect(status().isNotFound());
    }
}
