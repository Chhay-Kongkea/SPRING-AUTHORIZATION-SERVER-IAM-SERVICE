package kh.edu.istad.iam.rest.dto.response;

import kh.edu.istad.iam.domain.result.AdminOverviewResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminOverviewResponse(long totalUsers, long activeUsers, long disabledUsers,
                                    long totalRoles, long totalPermissions, long totalClients,
                                    List<Activity> recentActivity) {
    public record Activity(UUID id, String eventType, String description, Instant occurredAt) {}
    public static AdminOverviewResponse from(AdminOverviewResult r) {
        return new AdminOverviewResponse(r.totalUsers(), r.activeUsers(), r.disabledUsers(), r.totalRoles(),
                r.totalPermissions(), r.totalClients(), r.recentActivity().stream()
                        .map(a -> new Activity(a.id(), a.eventType(), a.description(), a.occurredAt())).toList());
    }
}
