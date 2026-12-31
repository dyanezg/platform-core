package dev.platform.starter.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;

class PlatformExceptionHandlerTest {

    private final PlatformExceptionHandler handler = new PlatformExceptionHandler();

    @Test
    void returnsForbiddenProblemDetailOnAccessDenied() {
        ProblemDetail problem = handler.handleAccessDenied(new AccessDeniedException("denied"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getTitle()).isEqualTo("Forbidden");
        assertThat(problem.getDetail()).isEqualTo("Access denied");
    }

    @Test
    void returnsGenericInternalServerErrorWithoutLeakingDetails() {
        ProblemDetail problem = handler.handleGeneric(new RuntimeException("db password leak"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(problem.getDetail()).isEqualTo("Internal server error");
    }
}
