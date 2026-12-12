package kh.edu.istad.iam.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_activity", indexes = @Index(name = "ix_account_activity_user_time", columnList = "user_uuid, occurred_at"))
public class AccountActivityJpaEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "user_uuid", nullable = false) private UUID userUuid;
    @Column(name = "event_type", nullable = false, length = 80) private String eventType;
    @Column(nullable = false, length = 500) private String description;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
    public UUID getId() { return id; }
    public UUID getUserUuid() { return userUuid; }
    public void setUserUuid(UUID value) { userUuid = value; }
    public String getEventType() { return eventType; }
    public void setEventType(String value) { eventType = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant value) { occurredAt = value; }
}
