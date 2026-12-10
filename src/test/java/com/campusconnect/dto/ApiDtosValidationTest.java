package com.campusconnect.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

class ApiDtosValidationTest {

    @Test
    void registrationAllowsShortNonblankPasswordsButRejectsBlankPasswords() {
        try (var validatorFactory = Validation.buildDefaultValidatorFactory()) {
            var validator = validatorFactory.getValidator();

            assertTrue(validator.validate(new ApiDtos.RegisterRequest("student", "x")).isEmpty());
            assertFalse(validator.validate(new ApiDtos.RegisterRequest("student", " ")).isEmpty());
        }
    }
}
