package com.miorg.products.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void integrityViolationIsConflictWithoutInternals() {
        ProblemDetail problem = handler.integrity(new DataIntegrityViolationException("constraint UK_PRODUCTS_SKU"));
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getDetail()).doesNotContain("UK_PRODUCTS_SKU");
    }

    @Test
    void optimisticLockIsConflict() {
        ProblemDetail problem = handler.concurrent(new ObjectOptimisticLockingFailureException(Object.class, "id"));
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
    }

    @Test
    void invalidRequestListsTheField() {
        ProblemDetail problem = handler.invalidRequest(
                new com.miorg.products.service.InvalidRequestException("sort", "sort inválido"));
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getProperties()).containsEntry("errors", Map.of("sort", "sort inválido"));
    }
}
