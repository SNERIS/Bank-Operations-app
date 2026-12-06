package com.my1project.my1projecg.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserRegistrationDTOTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private UserRegistrationDTO validDto() {
        UserRegistrationDTO dto = new UserRegistrationDTO();
        dto.setUsername("filan");
        dto.setPassword("sekret123");
        dto.setRoleName("USER");
        return dto;
    }

    @Test
    void validDto_hasNoViolations() {
        assertTrue(validator.validate(validDto()).isEmpty());
    }

    @Test
    void blankUsername_failsValidation() {
        UserRegistrationDTO dto = validDto();
        dto.setUsername(" ");

        Set<ConstraintViolation<UserRegistrationDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }

    @Test
    void shortPassword_failsValidation() {
        UserRegistrationDTO dto = validDto();
        dto.setPassword("shkurt");

        Set<ConstraintViolation<UserRegistrationDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("password")));
    }

    @Test
    void missingRole_failsValidation() {
        UserRegistrationDTO dto = validDto();
        dto.setRoleName(null);

        assertFalse(validator.validate(dto).isEmpty());
    }
}
