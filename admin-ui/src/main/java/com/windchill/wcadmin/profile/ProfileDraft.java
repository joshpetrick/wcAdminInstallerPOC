package com.windchill.wcadmin.profile;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Form-backing bean for creating a generator-compatible foundation profile. */
public class ProfileDraft {
    @NotBlank(message = "Profile ID is required")
    @Pattern(regexp = "[a-z0-9][a-z0-9.-]{2,149}",
        message = "Profile ID must use lowercase letters, numbers, dots, or hyphens")
    private String profileId;

    @NotBlank(message = "Display name is required") private String displayName;

    @NotBlank(message = "Windchill version is required")
    @Pattern(regexp = "\\d+\\.\\d+\\.\\d+\\.\\d+",
        message = "Windchill version must contain four numeric parts, for example 13.1.2.0")
    private String windchillVersion;

    @NotBlank(message = "Artifact version is required") private String artifactVersion;

    @Min(value = 1, message = "CPU count must be at least 1")
    @Max(value = 32, message = "CPU count cannot exceed 32")
    private int cpus = 6;

    @Min(value = 4096, message = "VM memory must be at least 4096 MB")
    @Max(value = 131072, message = "VM memory cannot exceed 131072 MB")
    private int memoryMb = 12288;

    @Min(value = 40, message = "Primary disk must be at least 40 GB")
    @Max(value = 2048, message = "Primary disk cannot exceed 2048 GB")
    private int diskGb = 250;

    @Pattern(regexp = "8|9", message = "AlmaLinux major must be 8 or 9")
    private String osMajor = "9";

    @Min(value = 6, message = "Minimum AlmaLinux minor version must be at least 6")
    @Max(value = 99, message = "Minimum AlmaLinux minor version cannot exceed 99")
    private int minimumMinorVersion = 6;

    @Min(value = 11, message = "Java major must be at least 11")
    @Max(value = 21, message = "Java major cannot exceed 21")
    private int javaMajor = 21;

    @Pattern(regexp = "2019|2022", message = "SQL Server release must be 2019 or 2022")
    private String sqlMajor = "2022";

    @Min(value = 1024, message = "SQL maximum memory must be at least 1024 MB")
    @Max(value = 129024, message = "SQL maximum memory cannot exceed 129024 MB")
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
