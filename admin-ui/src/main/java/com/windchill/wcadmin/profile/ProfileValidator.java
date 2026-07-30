package com.windchill.wcadmin.profile;

import java.util.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.stereotype.Component;

@Component
public class ProfileValidator {
    public List<String> validate(JsonNode p) {
        List<String> e = new ArrayList<>();
        for (String n : List.of("profileId", "displayName", "windchillVersion",
                 "compatibilityStatus", "provider", "artifactVersion", "baseOperatingSystem", "vm",
                 "java", "database", "paths"))
            if (!p.has(n))
                e.add("Missing " + n);
        if (!"virtualbox".equals(p.path("provider").asText()))
            e.add("Only virtualbox is supported");
        if (!"POC_NOT_CERTIFIED".equals(p.path("compatibilityStatus").asText()))
            e.add("Compatibility must be POC_NOT_CERTIFIED");
        var db = p.path("database");
        if (!"SQLSERVER".equals(db.path("provider").asText()))
            e.add("Only SQLSERVER is active");
        var sql = db.path("sqlServer");
        String major = sql.path("majorVersion").asText(),
               os = p.path("baseOperatingSystem").path("majorVersion").asText();
        if ((major.equals("2019") && !os.equals("8")) || (major.equals("2022") && !os.equals("9")))
            e.add("SQL Server release must match OS major");
        if (sql.path("maxMemoryMb").asInt() + 2048 >= p.path("vm").path("memoryMb").asInt())
            e.add("VM memory must exceed database maximum plus 2048 MB OS overhead");
        if ("PINNED".equals(sql.path("packageVersionPolicy").asText())
            && sql.path("pinnedPackageVersion").asText().isBlank())
            e.add("Pinned package version is required");
        return e;
    }
}
