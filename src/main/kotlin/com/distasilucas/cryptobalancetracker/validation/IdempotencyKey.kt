package com.distasilucas.cryptobalancetracker.validation

import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_MAX_LENGTH
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_SIZE
import jakarta.validation.Constraint
import jakarta.validation.Payload
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import kotlin.reflect.KClass

@Target(AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [])
@NotBlank(message = IDEMPOTENCY_KEY_NOT_BLANK)
@Size(max = IDEMPOTENCY_KEY_MAX_LENGTH, message = IDEMPOTENCY_KEY_SIZE)
annotation class IdempotencyKey(
    val message: String = "Invalid idempotency key",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)
