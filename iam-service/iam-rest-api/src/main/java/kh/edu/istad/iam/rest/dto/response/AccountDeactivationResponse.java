package kh.edu.istad.iam.rest.dto.response;
import java.time.Instant;
import java.util.UUID;
public record AccountDeactivationResponse(UUID id, String status, String reason, Instant requestedAt) { }
