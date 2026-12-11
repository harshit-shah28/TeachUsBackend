package com.teachus.backend.validation;

import com.teachus.backend.entity.Role;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidRoleValidator implements ConstraintValidator<ValidRole, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        for (Role.RoleName role : Role.RoleName.values()) {
            if (role.name().equalsIgnoreCase(value.trim())) {
                return true;
            }
        }
        return false;
    }
}