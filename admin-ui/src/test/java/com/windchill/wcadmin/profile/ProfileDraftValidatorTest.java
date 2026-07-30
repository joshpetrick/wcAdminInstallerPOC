package com.windchill.wcadmin.profile;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;

class ProfileDraftValidatorTest {
    private final ProfileDraftValidator validator = new ProfileDraftValidator();

    @Test
    void identifiesDatabaseOsAndMemoryErrorsOnTheirFields() {
        ProfileDraft draft = new ProfileDraft();
        draft.setOsMajor("8");
        draft.setSqlMajor("2022");
        draft.setMemoryMb(6144);
        draft.setMaxMemoryMb(4096);
        var errors = new BeanPropertyBindingResult(draft, "profile");

        validator.validate(draft, errors);

        assertTrue(errors.hasFieldErrors("osMajor"));
        assertTrue(errors.hasFieldErrors("sqlMajor"));
        assertTrue(errors.hasFieldErrors("memoryMb"));
        assertTrue(errors.hasFieldErrors("maxMemoryMb"));
    }
}
