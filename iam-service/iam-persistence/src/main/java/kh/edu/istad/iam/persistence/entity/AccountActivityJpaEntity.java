package kh.edu.istad.iam.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_activity")
public class AccountActivityJpaEntity {
    @Id @Column(name = "id", nullable = false) private UUID id = UUID.randomUUID();
    @Column(name = "user_uuid", nullable = false) private UUID userId;
    @Column(name = "event_type", nullable = false, length = 80) private String eventType;
    @Column(nullable = false, length = 500) private String description;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt = Instant.now();
    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID value) { userId = value; }
    public String getEventType() { return eventType; }
    public void setEventType(String value) { eventType = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant value) { occurredAt = value; }
}
