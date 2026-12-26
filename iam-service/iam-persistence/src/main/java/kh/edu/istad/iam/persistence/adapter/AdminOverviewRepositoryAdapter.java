package kh.edu.istad.iam.persistence.adapter;

import kh.edu.istad.iam.domain.port.out.AdminOverviewRepository;
import kh.edu.istad.iam.domain.result.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class AdminOverviewRepositoryAdapter implements AdminOverviewRepository {
    private final JdbcTemplate jdbc;
    public AdminOverviewRepositoryAdapter(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public AdminOverviewResult load() {
        Long total = count("select count(*) from users where is_deleted = false");
        Long active = count("select count(*) from users where is_deleted = false and enabled = true");
        Long roles = count("select count(*) from roles where is_deleted = false");
        Long permissions = count("select count(*) from permissions where is_deleted = false");
        Long clients = count("select count(*) from oauth2_registered_client");
        List<AccountActivityResult> activity = jdbc.query("""
                select id, event_type, description, occurred_at from account_activity
                 order by occurred_at desc limit 10
                """, (rs, n) -> new AccountActivityResult(rs.getObject("id", java.util.UUID.class),
                rs.getString("event_type"), rs.getString("description"), rs.getTimestamp("occurred_at").toInstant()));
        return new AdminOverviewResult(total, active, total - active, roles, permissions, clients, activity);
    }
    private Long count(String sql) { return jdbc.queryForObject(sql, Long.class); }
}
