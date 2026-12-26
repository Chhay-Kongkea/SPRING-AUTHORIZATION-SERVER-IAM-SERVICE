package kh.edu.istad.iam.domain.result;

import java.time.Instant;
import java.util.UUID;

public record AccountDeactivationResult(
        UUID id,
        String status,
        String reason,
        Instant requestedAt) {
}
