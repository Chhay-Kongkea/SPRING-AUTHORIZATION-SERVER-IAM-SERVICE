package kh.edu.istad.iam.rest.dto.response;
import java.time.Instant;
public record LoginAttemptResponse(boolean successful, Instant occurredAt, String ipAddress, String userAgent, String failureReason) { }
