package com.distasilucas.cryptobalancetracker.validation

import com.distasilucas.cryptobalancetracker.validation.crypto.CryptoInputRules
import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import kotlin.reflect.KClass

@Target(AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [IdempotencyKeyValidator::class])
annotation class IdempotencyKey(
    val message: String = "Invalid idempotency key",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class IdempotencyKeyValidator : ConstraintValidator<IdempotencyKey, String?> {

    override fun isValid(value: String?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(CryptoInputRules.idempotencyKeyViolations(value))
}
