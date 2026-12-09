package kh.edu.istad.iam.infrastructure.social;

import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TelegramPendingRegistrationServiceTest {

    @Test
    void rejectsInvalidEmailBeforeCreatingVerificationRequest() {
        TelegramPendingRegistrationService service = service(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.requestEmail("pending-token", "not-an-email"));
    }

    @Test
    void rejectsDuplicateEmailAndDoesNotStartVerification() {
        TelegramPendingRegistrationService service = service(true);

        assertThrows(ConflictDomainException.class,
                () -> service.requestEmail("pending-token", "existing@example.com"));
    }

    private TelegramPendingRegistrationService service(boolean emailExists) {
        UserRepository users = mock(UserRepository.class);
        when(users.existsByEmail("existing@example.com")).thenReturn(emailExists);
        return new TelegramPendingRegistrationService(
                mock(JdbcTemplate.class), mock(FederatedIdentityProvisioner.class),
                users, mock(JavaMailSender.class),
                "sender@example.com", "http://localhost:9000");
    }
}
