package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.usecase.AuditLogService;
import kh.edu.istad.iam.rest.dto.response.AuditLogResponse;
import kh.edu.istad.iam.rest.dto.response.PageResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Read-only audit log API. Modification and deletion endpoints are intentionally omitted.
 */
@RestController
@RequestMapping("/api/admin/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditLogController {

    private final AuditLogService auditLogService;

    public AdminAuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public PageResponse<AuditLogResponse> list(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "occurredAt") String sort,
            @RequestParam(name = "direction", defaultValue = "DESC") PageQuery.SortDirection direction,
            @RequestParam(name = "action", required = false) String action,
            @RequestParam(name = "targetType", required = false) String targetType,
            @RequestParam(name = "targetId", required = false) String targetId,
            @RequestParam(name = "actor", required = false) String actor,
            @RequestParam(name = "outcome", required = false) String outcome,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        return PageResponse.from(
                auditLogService.search(
                        action, targetType, targetId, actor, outcome, search, from, to,
                        new PageQuery(page, Math.min(Math.max(size, 1), 100), sort, direction)
                ),
                AuditLogResponse::from
        );
    }
}
