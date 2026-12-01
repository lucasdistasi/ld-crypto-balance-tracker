package com.distasilucas.cryptobalancetracker.validation

import jakarta.validation.ConstraintValidatorContext

internal fun ConstraintValidatorContext.addViolations(violations: List<String>): Boolean {
    if (violations.isEmpty()) return true

    disableDefaultConstraintViolation()
    violations.forEach { buildConstraintViolationWithTemplate(it).addConstraintViolation() }

    return false
}
