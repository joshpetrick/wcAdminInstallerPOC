package com.windchill.wcadmin.profile;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Form-backing bean for creating a generator-compatible foundation profile. */
public class ProfileDraft {
    @NotBlank @Pattern(regexp = "[a-z0-9][a-z0-9.-]{2,149}") private String profileId;

    @NotBlank private String displayName;

    @NotBlank @Pattern(regexp = "\\d+\\.\\d+\\.\\d+\\.\\d+") private String windchillVersion;

    @NotBlank private String artifactVersion;

    @Min(1) @Max(32) private int cpus = 6;

    @Min(4096) @Max(131072) private int memoryMb = 12288;

    @Min(40) @Max(2048) private int diskGb = 250;

    private String osMajor = "9";
    private int minimumMinorVersion = 6;
    private int javaMajor = 21;
    private String sqlMajor = "2022";
    private int maxMemoryMb = 4096;

    public String getProfileId() {
        return profileId;
    }

    public void setProfileId(String profileId) {
        this.profileId = profileId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getWindchillVersion() {
        return windchillVersion;
    }

    public void setWindchillVersion(String windchillVersion) {
        this.windchillVersion = windchillVersion;
    }

    public String getArtifactVersion() {
        return artifactVersion;
    }

    public void setArtifactVersion(String artifactVersion) {
        this.artifactVersion = artifactVersion;
    }

    public int getCpus() {
        return cpus;
    }

    public void setCpus(int cpus) {
        this.cpus = cpus;
    }

    public int getMemoryMb() {
        return memoryMb;
    }

    public void setMemoryMb(int memoryMb) {
        this.memoryMb = memoryMb;
    }

    public int getDiskGb() {
        return diskGb;
    }

    public void setDiskGb(int diskGb) {
        this.diskGb = diskGb;
    }

    public String getOsMajor() {
        return osMajor;
    }

    public void setOsMajor(String osMajor) {
        this.osMajor = osMajor;
    }

    public int getMinimumMinorVersion() {
        return minimumMinorVersion;
    }

    public void setMinimumMinorVersion(int minimumMinorVersion) {
        this.minimumMinorVersion = minimumMinorVersion;
    }

    public int getJavaMajor() {
        return javaMajor;
    }

    public void setJavaMajor(int javaMajor) {
        this.javaMajor = javaMajor;
    }

    public String getSqlMajor() {
        return sqlMajor;
    }

    public void setSqlMajor(String sqlMajor) {
        this.sqlMajor = sqlMajor;
    }

    public int getMaxMemoryMb() {
        return maxMemoryMb;
    }

    public void setMaxMemoryMb(int maxMemoryMb) {
        this.maxMemoryMb = maxMemoryMb;
    }
}
