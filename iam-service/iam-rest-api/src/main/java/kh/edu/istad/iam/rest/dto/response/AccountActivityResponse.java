package kh.edu.istad.iam.rest.dto.response;
import java.time.Instant;
import java.util.UUID;
public record AccountActivityResponse(UUID id, String eventType, String description, Instant occurredAt) { }
