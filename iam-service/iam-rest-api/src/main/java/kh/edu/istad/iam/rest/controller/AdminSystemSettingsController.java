package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.result.SystemSettingResult;
import kh.edu.istad.iam.domain.usecase.SystemSettingsService;
import kh.edu.istad.iam.rest.dto.request.UpdateSystemSettingRequest;
import kh.edu.istad.iam.rest.dto.response.SystemSettingResponse;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/settings")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSystemSettingsController {

    private final SystemSettingsService settingsService;
    private final CurrentActorProvider actorProvider;
    private final RequestAuditSupport audit;

    public AdminSystemSettingsController(
            SystemSettingsService settingsService,
            CurrentActorProvider actorProvider,
            RequestAuditSupport audit
    ) {
        this.settingsService = settingsService;
        this.actorProvider = actorProvider;
        this.audit = audit;
    }

    @GetMapping
    public List<SystemSettingResponse> list() {
        return settingsService.listAll().stream().map(SystemSettingResponse::from).toList();
    }

    @GetMapping("/{key:.+}")
    public SystemSettingResponse get(@PathVariable("key") String key) {
        return SystemSettingResponse.from(settingsService.get(key));
    }

    @PutMapping("/{key:.+}")
    public SystemSettingResponse update(
            @PathVariable("key") String key,
            @Valid @RequestBody UpdateSystemSettingRequest request
    ) {
        SystemSettingResult before = settingsService.get(key);
        SystemSettingResult updated = settingsService.update(key, request.value(), actorProvider.getCurrentActorUsername());
        audit.record("SYSTEM_SETTING_UPDATED", "SETTING", key, updated.label(),
                "SUCCESS", Map.of("oldValue", before.value(), "newValue", updated.value()));
        return SystemSettingResponse.from(updated);
    }
}
