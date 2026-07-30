package com.windchill.wcadmin.profile;

import jakarta.validation.constraints.*;

public class ProfileDraft {
    @NotBlank @Pattern(regexp = "[a-z0-9][a-z0-9.-]{2,149}") public String profileId;
    @NotBlank public String displayName;
    @NotBlank @Pattern(regexp = "\\d+\\.\\d+\\.\\d+\\.\\d+") public String windchillVersion;
    @NotBlank public String artifactVersion;
    @Min(1) @Max(32) public int cpus = 6;
    @Min(4096) @Max(131072) public int memoryMb = 12288;
    @Min(40) @Max(2048) public int diskGb = 250;
    public String osMajor = "9";
    public int minimumMinorVersion = 6;
    public int javaMajor = 21;
    public String sqlMajor = "2022";
    public int maxMemoryMb = 4096;
}
