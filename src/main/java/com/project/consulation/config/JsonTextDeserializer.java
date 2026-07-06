package com.project.consulation.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

/**
 * Allows LONGTEXT JSON snapshot fields to accept either JSON text or native JSON objects from Dify.
 */
public class JsonTextDeserializer extends JsonDeserializer<String> {

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        JsonToken token = parser.currentToken();
        if (token == null) {
            token = parser.nextToken();
        }
        if (token == null || token == JsonToken.VALUE_NULL) {
            return null;
        }
        if (token == JsonToken.VALUE_STRING) {
            return parser.getValueAsString();
        }
        if (token.isScalarValue()) {
            return parser.getValueAsString();
        }
        JsonNode node = parser.readValueAsTree();
        return node == null || node.isNull() ? null : node.toString();
    }
}
