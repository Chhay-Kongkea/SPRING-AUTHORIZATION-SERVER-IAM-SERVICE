package kh.edu.istad.iam.infrastructure.session;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcSecuritySessionRepository implements SecuritySessionRepository {
    private final JdbcTemplate jdbc;

    public JdbcSecuritySessionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public SecuritySessionResult createOrTouch(String authorizationId, UUID userId, Instant expiresAt,
                                               String ipAddress, String userAgent) {
        UUID id = jdbc.query("select id from iam_security_session where authorization_id = ?",
                rs -> rs.next() ? (UUID) rs.getObject(1) : null, authorizationId);
        if (id == null) {
            id = UUID.randomUUID();
            jdbc.update("""
                    insert into iam_security_session
                      (id, user_uuid, authorization_id, created_at, last_activity_at, expires_at, ip_address, user_agent)
                    values (?, ?, ?, current_timestamp, current_timestamp, ?, ?, ?)
                    """, id, userId, authorizationId, Timestamp.from(expiresAt), ipAddress, userAgent);
        } else {
            jdbc.update("""
                    update iam_security_session
                       set last_activity_at = current_timestamp,
                           expires_at = ?, ip_address = coalesce(?, ip_address),
                           user_agent = coalesce(?, user_agent)
                     where id = ? and revoked_at is null
                    """, Timestamp.from(expiresAt), ipAddress, userAgent, id);
        }
        return findById(id).orElseThrow();
    }

    @Override
    public List<SecuritySessionResult> findActiveByUserId(UUID userId, Instant now, UUID currentSessionId) {
        return jdbc.query("""
                select id, user_uuid, authorization_id, created_at, last_activity_at, expires_at,
                       ip_address, user_agent, revoked_at
                  from iam_security_session
                 where user_uuid = ? and revoked_at is null and expires_at > ?
                 order by last_activity_at desc
                """, (rs, rowNum) -> map(rs, currentSessionId), userId, Timestamp.from(now));
    }

    @Override
    public List<SecuritySessionResult> findAllByUserId(UUID userId, Instant now) {
        return jdbc.query("""
                select id, user_uuid, authorization_id, created_at, last_activity_at, expires_at,
                       ip_address, user_agent, revoked_at
                  from iam_security_session
                 where user_uuid = ?
                 order by last_activity_at desc
                """, (rs, rowNum) -> map(rs, null), userId);
    }

    @Override
    public Optional<SecuritySessionResult> findById(UUID sessionId) {
        return jdbc.query("""
                select id, user_uuid, authorization_id, created_at, last_activity_at, expires_at,
                       ip_address, user_agent, revoked_at
                  from iam_security_session where id = ?
                """, (rs, rowNum) -> map(rs, null), sessionId).stream().findFirst();
    }

    @Override
    public void revoke(UUID sessionId, Instant revokedAt) {
        jdbc.update("update iam_security_session set revoked_at = ? where id = ? and revoked_at is null",
                Timestamp.from(revokedAt), sessionId);
    }

    @Override
    public void revokeOthers(UUID userId, UUID currentSessionId, Instant revokedAt) {
        jdbc.update("""
                update iam_security_session set revoked_at = ?
                 where user_uuid = ? and revoked_at is null and id <> ? and expires_at > current_timestamp
                """, Timestamp.from(revokedAt), userId, currentSessionId);
    }

    @Override
    public int revokeAll(UUID userId, Instant revokedAt) {
        return jdbc.update("""
                update iam_security_session set revoked_at = ?
                 where user_uuid = ? and revoked_at is null
                """, Timestamp.from(revokedAt), userId);
    }

    @Override
    public boolean isActive(UUID sessionId, Instant now) {
        Integer count = jdbc.queryForObject("""
                select count(*) from iam_security_session
                 where id = ? and revoked_at is null and expires_at > ?
                """, Integer.class, sessionId, Timestamp.from(now));
        return count != null && count == 1;
    }

    @Override
    public void touch(UUID sessionId, Instant now) {
        jdbc.update("""
                update iam_security_session set last_activity_at = ?
                 where id = ? and revoked_at is null and expires_at > ?
                """, Timestamp.from(now), sessionId, Timestamp.from(now));
    }

    private SecuritySessionResult map(java.sql.ResultSet rs, UUID currentSessionId) throws java.sql.SQLException {
        UUID id = (UUID) rs.getObject("id");
        return new SecuritySessionResult(
                id,
                (UUID) rs.getObject("user_uuid"),
                rs.getString("authorization_id"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("last_activity_at").toInstant(),
                rs.getTimestamp("expires_at").toInstant(),
                rs.getString("ip_address"),
                rs.getString("user_agent"),
                rs.getTimestamp("revoked_at") != null,
                id.equals(currentSessionId));
    }
}
