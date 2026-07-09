package com.distasilucas.cryptobalancetracker.validation

import tools.jackson.core.JsonParser
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.deser.std.StdDeserializer

class TrimDeserializer : StdDeserializer<String>(String::class.java) {

    override fun deserialize(jsonParser: JsonParser, context: DeserializationContext): String? {
        val text = jsonParser.string ?: return null
        return text.trim().replace(Regex(" +"), " ")
    }
}
