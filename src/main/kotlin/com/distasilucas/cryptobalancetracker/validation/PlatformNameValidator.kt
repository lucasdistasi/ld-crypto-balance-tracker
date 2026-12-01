package com.distasilucas.cryptobalancetracker.validation

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class PlatformNameValidator : ConstraintValidator<ValidPlatformName, String?> {

    override fun isValid(value: String?, context: ConstraintValidatorContext): Boolean {
        val violations = PlatformNameRules.violations(value)
        if (violations.isEmpty()) {
            return true
        }

        context.disableDefaultConstraintViolation()
        violations.forEach { message ->
            context.buildConstraintViolationWithTemplate(message).addConstraintViolation()
        }

        return false
    }
}
