package com.gitupskill.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = GitHubUsernameValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidGitHubUsername {

    String message() default "Invalid GitHub username format. Use 1-39 alphanumeric characters or single hyphens.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
