package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.rest.dto.response.AdminOverviewResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/overview")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOverviewController {
    private final JdbcTemplate jdbc;

    public AdminOverviewController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public AdminOverviewResponse overview() {
        return new AdminOverviewResponse(
                count("SELECT COUNT(*) FROM users WHERE is_deleted = FALSE"),
                count("SELECT COUNT(*) FROM users WHERE is_deleted = FALSE AND enabled = TRUE"),
                count("SELECT COUNT(*) FROM roles WHERE is_deleted = FALSE"),
                count("SELECT COUNT(*) FROM permissions WHERE is_deleted = FALSE"),
                count("SELECT COUNT(*) FROM oauth2_registered_client"),
                jdbc.query("""
                        SELECT event_type, description, occurred_at
                        FROM account_activity ORDER BY occurred_at DESC LIMIT 10
                        """, (rs, row) -> new AdminOverviewResponse.Activity(
                        rs.getString("event_type"), rs.getString("description"), rs.getTimestamp("occurred_at").toInstant()))) ;
    }

    private long count(String sql) {
        Long value = jdbc.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }
}
