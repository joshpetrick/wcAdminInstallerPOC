package com.windchill.wcadmin.security;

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
