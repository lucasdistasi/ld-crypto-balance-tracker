package com.distasilucas.cryptobalancetracker.validation

import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.deser.std.StdDeserializer

class StrictLongDeserializer : StdDeserializer<Long>(Long::class.javaObjectType) {

    override fun deserialize(jsonParser: JsonParser, context: DeserializationContext): Long {
        require(jsonParser.currentToken() == JsonToken.VALUE_NUMBER_INT) {
            "Value must be provided as a JSON integer"
        }

        return jsonParser.longValue
    }
}
