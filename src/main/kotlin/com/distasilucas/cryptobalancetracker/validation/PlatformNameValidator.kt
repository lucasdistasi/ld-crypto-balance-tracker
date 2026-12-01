package com.distasilucas.cryptobalancetracker.validation

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class PlatformNameValidator : ConstraintValidator<ValidPlatformName, String?> {

    override fun isValid(value: String?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(PlatformNameRules.violations(value))
}
