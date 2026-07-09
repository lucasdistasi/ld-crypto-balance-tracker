package com.distasilucas.cryptobalancetracker.validation

import io.mockk.every
import io.mockk.mockk
import tools.jackson.core.JsonParser
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.ObjectMapper
import kotlin.test.assertEquals

class TrimDeserializerTest {

    private val deserializer = TrimDeserializer()
    private val mapper = ObjectMapper()
    private val context: DeserializationContext = mockk()

    @Test
    fun `should return string null for json null value`() {
        val parser = mapper.createParser("null")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals("null", result)
    }

    @Test
    fun `should return null when parser string is null`() {
        val parser = mockk<JsonParser>()
        every { parser.string } returns null

        val result = deserializer.deserialize(parser, context)

        assertEquals(null, result)
    }

    @Test
    fun `should return empty string for empty string`() {
        val parser = mapper.createParser("\"\"")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals("", result)
    }

    @ParameterizedTest
    @CsvSource(
        "' ', ''",
        "'  ', ''",
        "'   ', ''",
        "'    ', ''",
        "'     ', ''"
    )
    fun `should trim only spaces`(input: String, expected: String) {
        val parser = mapper.createParser("\"$input\"")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals(expected, result)
    }

    @ParameterizedTest
    @CsvSource(
        "' A', A",
        "'  A', A",
        "'   A', A",
        "'    A', A"
    )
    fun `should trim leading spaces`(input: String, expected: String) {
        val parser = mapper.createParser("\"$input\"")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals(expected, result)
    }

    @ParameterizedTest
    @CsvSource(
        "'A ', A",
        "'A  ', A",
        "'A   ', A",
        "'A    ', A"
    )
    fun `should trim trailing spaces`(input: String, expected: String) {
        val parser = mapper.createParser("\"$input\"")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals(expected, result)
    }

    @ParameterizedTest
    @CsvSource(
        "'  A  ', A",
        "'   A   ', A",
        "'    A    ', A"
    )
    fun `should trim leading and trailing spaces`(input: String, expected: String) {
        val parser = mapper.createParser("\"$input\"")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals(expected, result)
    }

    @ParameterizedTest
    @CsvSource(
        "'A B', 'A B'",
        "'A  B', 'A B'",
        "'A   B', 'A B'",
        "'A    B', 'A B'",
        "'A     B', 'A B'"
    )
    fun `should collapse internal multiple spaces`(input: String, expected: String) {
        val parser = mapper.createParser("\"$input\"")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals(expected, result)
    }

    @ParameterizedTest
    @CsvSource(
        "'  A B  ', 'A B'",
        "'  A  B  ', 'A B'",
        "'   A   B   ', 'A B'",
        "'  A B C  ', 'A B C'",
        "'   A   B   C   ', 'A B C'"
    )
    fun `should collapse multiple internal and trim leading trailing spaces`(
        input: String,
        expected: String
    ) {
        val parser = mapper.createParser("\"$input\"")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals(expected, result)
    }

    @Test
    fun `should not modify clean string`() {
        val parser = mapper.createParser("\"Supplier\"")
        parser.nextToken()

        val result = deserializer.deserialize(parser, context)

        assertEquals("Supplier", result)
    }
}
