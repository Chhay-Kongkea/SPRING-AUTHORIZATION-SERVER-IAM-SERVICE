package kh.edu.istad.iam.domain.result;

import java.time.Instant;

public record SystemSettingResult(
        String key,
        String category,
        String label,
        String description,
        String valueType,
        String value,
        String defaultValue,
        Instant updatedAt,
        String updatedBy
) {
}
