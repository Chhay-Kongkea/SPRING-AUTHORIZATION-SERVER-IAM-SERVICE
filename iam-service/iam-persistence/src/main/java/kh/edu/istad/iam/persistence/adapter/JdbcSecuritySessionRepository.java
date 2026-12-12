package kh.edu.istad.iam.persistence.adapter;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
@Transactional
public class JdbcSecuritySessionRepository implements SecuritySessionRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcSecuritySessionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void create(
            UUID sessionId,
            UUID userId,
            Instant createdAt,
            String ipAddress,
            String userAgent
    ) {
        jdbcTemplate.update(
                """
                        INSERT INTO security_sessions (
                            id, user_uuid, created_at, last_activity_at,
                            ip_address, user_agent
                        ) VALUES (?, ?, ?, ?, ?, ?)
                        """,
                sessionId,
                userId,
                createdAt,
                createdAt,
                ipAddress,
                userAgent
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<SecuritySessionResult> findActiveByUserId(
            UUID userId,
            UUID currentSessionId
    ) {
        return jdbcTemplate.query(
                """
                        SELECT id, user_uuid, created_at, last_activity_at,
                               ip_address, user_agent
                        FROM security_sessions
                        WHERE user_uuid = ? AND revoked_at IS NULL
                        ORDER BY last_activity_at DESC
                        """,
                (rs, rowNum) -> new SecuritySessionResult(
                        rs.getObject("id", UUID.class),
                        rs.getObject("user_uuid", UUID.class),
                        rs.getTimestamp("created_at").toInstant(),
                        rs.getTimestamp("last_activity_at").toInstant(),
                        rs.getString("ip_address"),
                        rs.getString("user_agent"),
                        rs.getObject("id", UUID.class).equals(currentSessionId)
                ),
                userId
        );
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActive(UUID sessionId, UUID userId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM security_sessions
                        WHERE id = ? AND user_uuid = ? AND revoked_at IS NULL
                        """,
                Integer.class,
                sessionId,
                userId
        );
        return count != null && count == 1;
    }

    @Override
    public void touch(UUID sessionId, Instant lastActivityAt) {
        jdbcTemplate.update(
                "UPDATE security_sessions SET last_activity_at = ? "
                        + "WHERE id = ? AND revoked_at IS NULL",
                lastActivityAt,
                sessionId
        );
    }

    @Override
    public void revoke(UUID sessionId, UUID userId, Instant revokedAt) {
        jdbcTemplate.update(
                "UPDATE security_sessions SET revoked_at = ? "
                        + "WHERE id = ? AND user_uuid = ? AND revoked_at IS NULL",
                revokedAt,
                sessionId,
                userId
        );
    }

    @Override
    public void revokeAllExcept(
            UUID userId,
            UUID currentSessionId,
            Instant revokedAt
    ) {
        jdbcTemplate.update(
                """
                        UPDATE security_sessions
                        SET revoked_at = ?
                        WHERE user_uuid = ?
                          AND revoked_at IS NULL
                          AND (? IS NULL OR id <> ?)
                        """,
                revokedAt,
                userId,
                currentSessionId,
                currentSessionId
        );
    }
}
