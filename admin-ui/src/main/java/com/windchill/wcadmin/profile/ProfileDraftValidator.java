package com.windchill.wcadmin.profile;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;

/** Applies generator compatibility rules that involve more than one form field. */
@Component
public class ProfileDraftValidator {
    private static final int OPERATING_SYSTEM_MEMORY_OVERHEAD_MB = 2048;

    public void validate(ProfileDraft draft, Errors errors) {
        if (!databaseMatchesOperatingSystem(draft)) {
            String message = "SQL Server 2019 requires AlmaLinux 8; SQL Server 2022 requires "
                + "AlmaLinux 9";
            errors.rejectValue("osMajor", "profile.os.databaseMismatch", message);
            errors.rejectValue("sqlMajor", "profile.database.osMismatch", message);
        }

        if (draft.getMemoryMb() <= draft.getMaxMemoryMb() + OPERATING_SYSTEM_MEMORY_OVERHEAD_MB) {
            errors.rejectValue("memoryMb", "profile.memory.insufficient",
                "VM memory must exceed SQL maximum memory by more than 2048 MB");
            errors.rejectValue("maxMemoryMb", "profile.database.memoryTooHigh",
                "Reduce SQL memory or increase VM memory to leave more than 2048 MB for the OS");
        }
    }

    private boolean databaseMatchesOperatingSystem(ProfileDraft draft) {
        return "2019".equals(draft.getSqlMajor()) && "8".equals(draft.getOsMajor())
            || "2022".equals(draft.getSqlMajor()) && "9".equals(draft.getOsMajor());
    }
}
