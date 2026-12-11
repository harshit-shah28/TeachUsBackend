package com.teachus.backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = ValidRoleValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidRole {
    String message() default "Role must be one of STUDENT, PARENT, FACULTY, or ADMIN.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}