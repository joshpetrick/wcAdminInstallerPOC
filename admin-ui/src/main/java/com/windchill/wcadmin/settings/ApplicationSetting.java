package com.windchill.wcadmin.settings;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "application_setting")
public class ApplicationSetting {
    @Id public String settingKey;
    public String settingValue;
    @Version public long version;
    public Instant updatedAt;
    public String updatedBy;
}
