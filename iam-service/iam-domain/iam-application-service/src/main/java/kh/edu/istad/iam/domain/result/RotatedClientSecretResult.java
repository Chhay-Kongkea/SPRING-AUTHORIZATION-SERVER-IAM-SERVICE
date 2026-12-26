package kh.edu.istad.iam.domain.result;

import java.time.Instant;

public record RotatedClientSecretResult(
        String clientId,
        String clientSecret,
        Instant rotatedAt
) {
}
