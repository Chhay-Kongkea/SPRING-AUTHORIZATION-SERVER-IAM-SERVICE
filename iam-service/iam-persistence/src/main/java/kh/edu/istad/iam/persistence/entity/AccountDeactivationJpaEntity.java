package kh.edu.istad.iam.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_deactivation")
public class AccountDeactivationJpaEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "uuid", nullable = false, unique = true) private UUID uuid = UUID.randomUUID();
    @Column(name = "user_uuid", nullable = false, unique = true) private UUID userUuid;
    @Column(nullable = false, length = 30) private String status;
    @Column(length = 500) private String reason;
    @Column(name = "requested_at", nullable = false) private Instant requestedAt = Instant.now();
    public UUID getUuid() { return uuid; }
    public UUID getUserUuid() { return userUuid; }
    public void setUserUuid(UUID value) { userUuid = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public String getReason() { return reason; }
    public void setReason(String value) { reason = value; }
    public Instant getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Instant value) { requestedAt = value; }
}
