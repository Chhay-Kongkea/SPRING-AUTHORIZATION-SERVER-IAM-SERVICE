package kh.edu.istad.iam.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "system_settings")
public class SystemSettingJpaEntity {
    @Id
    @Column(name = "setting_key", nullable = false, length = 100)
    private String key;

    @Column(name = "category", nullable = false, length = 50)
    private String category;

    @Column(name = "label", nullable = false, length = 120)
    private String label;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "value_type", nullable = false, length = 20)
    private String valueType;

    @Column(name = "setting_value", nullable = false, length = 500)
    private String value;

    @Column(name = "default_value", nullable = false, length = 500)
    private String defaultValue;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by", nullable = false, length = 120)
    private String updatedBy;

    public SystemSettingJpaEntity() {
    }

    public String getKey() { return key; }
    public String getCategory() { return category; }
    public String getLabel() { return label; }
    public String getDescription() { return description; }
    public String getValueType() { return valueType; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public String getDefaultValue() { return defaultValue; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
}
