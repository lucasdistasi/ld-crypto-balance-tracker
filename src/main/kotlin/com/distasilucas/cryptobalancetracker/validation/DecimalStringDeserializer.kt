package com.distasilucas.cryptobalancetracker.validation

import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.deser.std.StdDeserializer

class DecimalStringDeserializer : StdDeserializer<String>(String::class.java) {

    override fun deserialize(jsonParser: JsonParser, context: DeserializationContext): String {
        require(jsonParser.currentToken() == JsonToken.VALUE_STRING) {
            "Decimal value must be provided as a JSON string"
        }

        return jsonParser.string.orEmpty().trim()
    }
}
