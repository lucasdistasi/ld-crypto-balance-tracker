package com.distasilucas.cryptobalancetracker.serialization

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside
import tools.jackson.core.JsonGenerator
import tools.jackson.databind.SerializationContext
import tools.jackson.databind.ValueSerializer
import tools.jackson.databind.annotation.JsonSerialize
import java.math.BigDecimal

/** Writes normalized BigDecimals as JSON strings, using plain notation instead of scientific notation. */
class NormalizedBigDecimalSerializer : ValueSerializer<BigDecimal>() {
    override fun serialize(value: BigDecimal, gen: JsonGenerator, context: SerializationContext) {
        gen.writeString(value.stripTrailingZeros().toPlainString())
    }
}

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
@JacksonAnnotationsInside
@JsonSerialize(using = NormalizedBigDecimalSerializer::class)
annotation class NormalizedBigDecimal
