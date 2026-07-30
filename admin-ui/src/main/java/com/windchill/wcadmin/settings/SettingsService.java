package com.windchill.wcadmin.settings;

import java.time.Instant;
import java.util.Optional;

import com.windchill.wcadmin.audit.AuditService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {
    final SettingRepository repo;
    final AuditService audit;
    @Value("${wcadmin.repository.foundation-root:}") String envFoundation;
    @Value("${wcadmin.repository.profile-root:}") String envProfile;

    SettingsService(SettingRepository r, AuditService a) {
        repo = r;
        audit = a;
    }

    public Optional<String> foundationRoot() {
        return value("foundationRepositoryRoot", envFoundation);
    }

    public Optional<String> profileRoot() {
        return value("profileRepositoryRoot", envProfile);
    }

    public Optional<String> value(String key, String env) {
        if (env != null && !env.isBlank())
            return Optional.of(env);
        return repo.findById(key).map(s -> s.settingValue).filter(v -> !v.isBlank());
    }

    @Transactional
    public void save(String foundation, String profile) {
        put("foundationRepositoryRoot", foundation);
        put("profileRepositoryRoot", profile);
        audit.record("REPOSITORY_SETTINGS_CHANGED", "SETTINGS", "repository", "SUCCESS",
            "Repository roots updated");
    }

    void put(String k, String v) {
        var s = repo.findById(k).orElseGet(() -> {
            var n = new ApplicationSetting();
            n.settingKey = k;
            return n;
        });
        s.settingValue = v == null ? "" : v.trim();
        s.updatedAt = Instant.now();
        s.updatedBy = "administrator";
        repo.save(s);
    }
}
