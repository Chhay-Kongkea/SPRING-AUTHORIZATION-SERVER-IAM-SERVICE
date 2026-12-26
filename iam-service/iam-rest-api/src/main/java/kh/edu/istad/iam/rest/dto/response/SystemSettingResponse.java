package kh.edu.istad.iam.rest.dto.response;

import kh.edu.istad.iam.domain.result.SystemSettingResult;

import java.time.Instant;

public record SystemSettingResponse(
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
    public static SystemSettingResponse from(SystemSettingResult r) {
        return new SystemSettingResponse(
                r.key(),
                r.category(),
                r.label(),
                r.description(),
                r.valueType(),
                r.value(),
                r.defaultValue(),
                r.updatedAt(),
                r.updatedBy()
        );
    }
}
