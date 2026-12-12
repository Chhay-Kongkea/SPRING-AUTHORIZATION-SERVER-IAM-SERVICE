package kh.edu.istad.iam.persistence.adapter;

import kh.edu.istad.iam.domain.port.out.LoginAttemptRepository;
import kh.edu.istad.iam.domain.result.LoginAttemptResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
@Transactional
public class JdbcLoginAttemptRepository implements LoginAttemptRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcLoginAttemptRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void record(
            UUID userId,
            String username,
            boolean successful,
            Instant occurredAt,
            String ipAddress,
            String userAgent,
            String failureReason
    ) {
        jdbcTemplate.update(
                """
                        INSERT INTO login_attempts (
                            user_uuid, username, successful, occurred_at,
                            ip_address, user_agent, failure_reason
                        ) VALUES (?, ?, ?, ?, ?, ?, ?)
                        """,
                userId,
                username,
                successful,
                occurredAt,
                ipAddress,
                userAgent,
                failureReason
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoginAttemptResult> findByUserId(UUID userId, int limit) {
        return jdbcTemplate.query(
                """
                        SELECT successful, occurred_at, ip_address,
                               user_agent, failure_reason
                        FROM login_attempts
                        WHERE user_uuid = ?
                        ORDER BY occurred_at DESC
                        LIMIT ?
                        """,
                (rs, rowNum) -> new LoginAttemptResult(
                        rs.getBoolean("successful"),
                        rs.getTimestamp("occurred_at").toInstant(),
                        rs.getString("ip_address"),
                        rs.getString("user_agent"),
                        rs.getString("failure_reason")
                ),
                userId,
                limit
        );
    }
}
