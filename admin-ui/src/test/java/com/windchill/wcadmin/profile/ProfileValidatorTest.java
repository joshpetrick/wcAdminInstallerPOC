package com.windchill.wcadmin.profile;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

class ProfileValidatorTest {
    @Test
    void rejectsProviderMismatch() throws Exception {
        var n = new ObjectMapper().readTree(
            "{\"provider\":\"virtualbox\",\"compatibilityStatus\":\"POC_NOT_CERTIFIED\","
            + "\"database\":{\"provider\":\"ORACLE\"}}");
        assertTrue(
            new ProfileValidator().validate(n).stream().anyMatch(x -> x.contains("SQLSERVER")));
    }
}
