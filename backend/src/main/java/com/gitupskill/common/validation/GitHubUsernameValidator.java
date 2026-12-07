package com.gitupskill.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class GitHubUsernameValidator implements ConstraintValidator<ValidGitHubUsername, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return false;
        }
        return GitHubUsername.isValid(value.trim());
    }
}
