package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.domain.usecase.GetAdminOverviewUseCase;
import kh.edu.istad.iam.rest.dto.response.AdminOverviewResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/overview")
public class AdminOverviewController {
    private final GetAdminOverviewUseCase overview;
    public AdminOverviewController(GetAdminOverviewUseCase overview) { this.overview = overview; }
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public AdminOverviewResponse get() { return AdminOverviewResponse.from(overview.execute()); }
}
