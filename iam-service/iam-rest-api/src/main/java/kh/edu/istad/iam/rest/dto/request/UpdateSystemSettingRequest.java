package kh.edu.istad.iam.rest.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateSystemSettingRequest(
        @NotNull @Size(max = 500) String value
) {
}
