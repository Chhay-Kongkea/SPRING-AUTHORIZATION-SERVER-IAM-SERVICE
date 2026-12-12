package kh.edu.istad.iam.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_deactivation_requests", indexes = @Index(name = "ix_deactivation_user_time", columnList = "user_uuid, requested_at"))
public class AccountDeactivationJpaEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "user_uuid", nullable = false) private UUID userUuid;
    @Column(nullable = false, length = 30) private String status;
    @Column(length = 500) private String reason;
    @Column(name = "requested_at", nullable = false) private Instant requestedAt;
    public UUID getId() { return id; }
    public UUID getUserUuid() { return userUuid; }
    public void setUserUuid(UUID value) { userUuid = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public String getReason() { return reason; }
    public void setReason(String value) { reason = value; }
    public Instant getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Instant value) { requestedAt = value; }
}
