package com.jobconnect.admin.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "admin_settings")
public class AdminSetting {
    @Id @Column(name = "setting_key", length = 80) private String key;
    @Column(name = "setting_value", nullable = false, length = 500) private String value;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    protected AdminSetting() {}
    public AdminSetting(String key, String value, Instant now) { this.key = key; this.value = value; this.updatedAt = now; }
    public void update(String value, Instant now) { this.value = value; this.updatedAt = now; }
    public String getKey() { return key; } public String getValue() { return value; } public Instant getUpdatedAt() { return updatedAt; }
}
