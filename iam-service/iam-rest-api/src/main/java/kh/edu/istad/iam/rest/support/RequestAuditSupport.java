package kh.edu.istad.iam.rest.support;

import jakarta.servlet.http.HttpServletRequest;
import kh.edu.istad.iam.domain.command.RecordAuditLogCommand;
import kh.edu.istad.iam.domain.usecase.AuditLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

@Component
public class RequestAuditSupport {
    private static final Logger log = LoggerFactory.getLogger(RequestAuditSupport.class);

    private final AuditLogService auditLogService;

    public RequestAuditSupport(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    public void record(String action, String targetType, String targetId, String targetName,
                       String outcome, Map<String, Object> metadata) {
        try {
            HttpServletRequest request = currentRequest();
            String ip = request == null ? null : request.getRemoteAddr();
            String userAgent = request == null ? null : request.getHeader("User-Agent");
            auditLogService.record(
                    new RecordAuditLogCommand(action, targetType, targetId, targetName, outcome, metadata),
                    ip,
                    userAgent
            );
        } catch (RuntimeException ex) {
            log.warn("Failed to persist audit log for action {} on {}/{}", action, targetType, targetId, ex);
        }
    }

    private static HttpServletRequest currentRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
    }
}
