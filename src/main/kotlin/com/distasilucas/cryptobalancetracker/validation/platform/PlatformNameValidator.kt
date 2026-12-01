package com.distasilucas.cryptobalancetracker.validation.platform

import com.distasilucas.cryptobalancetracker.validation.addViolations
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class PlatformNameValidator : ConstraintValidator<ValidPlatformName, String?> {

    override fun isValid(value: String?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(PlatformNameRules.violations(value))
}
