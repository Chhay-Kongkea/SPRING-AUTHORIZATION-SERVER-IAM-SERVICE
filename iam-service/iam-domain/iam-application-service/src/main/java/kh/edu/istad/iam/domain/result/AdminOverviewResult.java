package kh.edu.istad.iam.domain.result;

import java.time.Instant;
import java.util.List;

public record AdminOverviewResult(long totalUsers, long activeUsers, long disabledUsers,
                                  long totalRoles, long totalPermissions, long totalClients,
                                  List<AccountActivityResult> recentActivity) {}
