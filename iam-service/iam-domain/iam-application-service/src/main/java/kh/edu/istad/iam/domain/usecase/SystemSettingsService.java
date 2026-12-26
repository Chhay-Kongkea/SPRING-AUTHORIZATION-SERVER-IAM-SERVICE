package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.SystemSettingRepository;
import kh.edu.istad.iam.domain.result.SystemSettingResult;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class SystemSettingsService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final SystemSettingRepository repository;

    public SystemSettingsService(SystemSettingRepository repository) {
        this.repository = repository;
    }

    public List<SystemSettingResult> listAll() {
        return repository.findAll();
    }

    public SystemSettingResult get(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Setting key is required");
        }
        return repository.findByKey(key.trim())
                .orElseThrow(() -> new NotFoundDomainException("Setting not found: " + key));
    }

    public boolean isRegistrationEnabled() {
        return repository.findByKey("auth.registration_enabled")
                .map(s -> Boolean.parseBoolean(s.value()))
                .orElse(true);
    }

    public SystemSettingResult update(String key, String rawValue, String updatedBy) {
        SystemSettingResult current = get(key);
        String validated = validateValue(current.key(), current.valueType(), rawValue);
        return repository.update(current.key(), validated, updatedBy == null || updatedBy.isBlank() ? "system" : updatedBy);
    }

    private String validateValue(String key, String valueType, String rawValue) {
        if (rawValue == null) {
            throw new IllegalArgumentException("Setting value is required");
        }
        String value = rawValue.trim();
        return switch (valueType) {
            case "BOOLEAN" -> {
                String lower = value.toLowerCase(Locale.ROOT);
                if (!lower.equals("true") && !lower.equals("false")) {
                    throw new IllegalArgumentException("Setting " + key + " must be true or false");
                }
                yield lower;
            }
            case "INTEGER" -> {
                int parsed;
                try {
                    parsed = Integer.parseInt(value);
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Setting " + key + " must be a valid integer");
                }
                validateIntegerRange(key, parsed);
                yield String.valueOf(parsed);
            }
            case "EMAIL" -> {
                if (value.isBlank() || value.length() > 254 || !EMAIL_PATTERN.matcher(value).matches()) {
                    throw new IllegalArgumentException("Setting " + key + " must be a valid email address");
                }
                yield value;
            }
            case "LOCALE" -> {
                String lower = value.toLowerCase(Locale.ROOT);
                if (!lower.equals("en") && !lower.equals("km")) {
                    throw new IllegalArgumentException("Setting " + key + " must be either 'en' or 'km'");
                }
                yield lower;
            }
            default -> {
                if (value.isBlank() || value.length() > 120) {
                    throw new IllegalArgumentException("Setting " + key + " must be between 1 and 120 characters");
                }
                yield value;
            }
        };
    }

    private void validateIntegerRange(String key, int value) {
        switch (key) {
            case "security.max_failed_login_attempts" -> {
                if (value < 3 || value > 20) {
                    throw new IllegalArgumentException("Max failed login attempts must be between 3 and 20");
                }
            }
            case "security.password_min_length" -> {
                if (value < 12 || value > 64) {
                    throw new IllegalArgumentException("Minimum password length must be between 12 and 64");
                }
            }
            case "session.idle_timeout_minutes" -> {
                if (value < 5 || value > 1440) {
                    throw new IllegalArgumentException("Session idle timeout must be between 5 and 1440 minutes");
                }
            }
            default -> {
                if (value < 0) {
                    throw new IllegalArgumentException("Setting " + key + " cannot be negative");
                }
            }
        }
    }
}
