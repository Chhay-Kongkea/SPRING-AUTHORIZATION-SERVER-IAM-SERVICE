package kh.edu.istad.iam.domain.result;

import java.time.Instant;
import java.util.UUID;

public record AccountActivityResult(
        UUID id,
        String eventType,
        String description,
        Instant occurredAt) {
}
