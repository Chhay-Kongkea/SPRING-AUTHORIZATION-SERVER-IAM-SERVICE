package kh.edu.istad.iam.rest.dto.response;

import java.time.Instant;
import java.util.List;

public record AdminOverviewResponse(
        long totalUsers,
        long activeUsers,
        long totalRoles,
        long totalPermissions,
        long totalClients,
        List<Activity> recentActivity
) {
    public record Activity(String eventType, String description, Instant occurredAt) {
    }
}
