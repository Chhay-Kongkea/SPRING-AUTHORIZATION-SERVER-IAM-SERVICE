package kh.edu.istad.iam.rest.dto.request;

import jakarta.validation.constraints.Size;

public record DeactivationRequest(@Size(max = 500) String reason) { }
