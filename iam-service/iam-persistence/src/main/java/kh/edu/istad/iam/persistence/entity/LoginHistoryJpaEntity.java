package kh.edu.istad.iam.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "login_history")
public class LoginHistoryJpaEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "uuid", nullable = false, unique = true) private UUID uuid = UUID.randomUUID();
    @Column(name = "user_uuid", nullable = false) private UUID userUuid;
    @Column(nullable = false) private boolean successful;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt = Instant.now();
    @Column(name = "ip_address") private String ipAddress;
    @Column(name = "user_agent") private String userAgent;
    @Column(name = "failure_reason") private String failureReason;
    public Long getId() { return id; }
    public UUID getUuid() { return uuid; }
    public UUID getUserUuid() { return userUuid; }
    public void setUserUuid(UUID value) { userUuid = value; }
    public boolean isSuccessful() { return successful; }
    public void setSuccessful(boolean value) { successful = value; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant value) { occurredAt = value; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String value) { ipAddress = value; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String value) { userAgent = value; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String value) { failureReason = value; }
}
