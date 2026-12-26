package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.result.LoginAttemptResult;
import kh.edu.istad.iam.domain.result.PageResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface LoginHistoryRepository {
    void save(UUID userId, LoginAttemptResult attempt);

    List<LoginAttemptResult> findByUserId(UUID userId, int limit);

    default PageResult<LoginAttemptResult> search(
            UUID userId,
            Boolean successful,
            String search,
            Instant from,
            Instant to,
            PageQuery pageQuery
    ) {
        List<LoginAttemptResult> items = findByUserId(userId, pageQuery.size());
        return new PageResult<>(items, 0, pageQuery.size(), items.size(), items.isEmpty() ? 0 : 1, true, true);
    }
}
