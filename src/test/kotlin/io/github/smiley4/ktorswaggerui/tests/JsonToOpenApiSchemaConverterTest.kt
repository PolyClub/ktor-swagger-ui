package io.github.smiley4.ktorswaggerui.tests

import com.fasterxml.jackson.databind.ObjectMapper
import io.github.smiley4.ktorswaggerui.specbuilder.JsonToOpenApiSchemaConverter
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class JsonToOpenApiSchemaConverterTest : StringSpec({

    "converts the type and format" {
        // Arrange
        val json = """{ "type": "string", "format": "date-time" }"""

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.type shouldBe "string"
        schema.format shouldBe "date-time"
    }

    "converts the schema keyword" {
        // Arrange
        val json = """{ "${'$'}schema": "https://json-schema.org/draft/2019-09/schema", "type": "object" }"""

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.`$schema` shouldBe "https://json-schema.org/draft/2019-09/schema"
    }

    "leaves absent keywords unset" {
        // Arrange
        val json = """{ "type": "string" }"""

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.format.shouldBeNull()
        schema.items.shouldBeNull()
        schema.properties.shouldBeNull()
        schema.additionalProperties.shouldBeNull()
        schema.allOf.shouldBeNull()
        schema.anyOf.shouldBeNull()
        schema.required.shouldBeNull()
        schema.enum.shouldBeNull()
    }

    "converts the items of an array" {
        // Arrange
        val json = """{ "type": "array", "items": { "type": "integer" } }"""

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.type shouldBe "array"
        schema.items.type shouldBe "integer"
    }

    "converts the properties of an object" {
        // Arrange
        val json = """
            { "type": "object", "properties": { "name": { "type": "string" }, "age": { "type": "integer" } } }
        """.trimIndent()

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.properties.keys shouldContainExactlyInAnyOrder listOf("name", "age")
        schema.properties["name"]!!.type shouldBe "string"
        schema.properties["age"]!!.type shouldBe "integer"
    }

    "converts nested properties" {
        // Arrange
        val json = """
            { "type": "object", "properties": { "owner": { "type": "object", "properties": { "id": { "type": "integer" } } } } }
        """.trimIndent()

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.properties["owner"]!!.properties["id"]!!.type shouldBe "integer"
    }

    "converts additional properties" {
        // Arrange
        val json = """{ "type": "object", "additionalProperties": { "type": "string" } }"""

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.additionalProperties.let { (it as io.swagger.v3.oas.models.media.Schema<*>).type } shouldBe "string"
    }

    "converts allOf and anyOf in order" {
        // Arrange
        val json = """
            {
              "allOf": [ { "type": "string" }, { "type": "integer" } ],
              "anyOf": [ { "type": "boolean" }, { "type": "number" } ]
            }
        """.trimIndent()

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.allOf.map { it.type } shouldContainExactly listOf("string", "integer")
        schema.anyOf.map { it.type } shouldContainExactly listOf("boolean", "number")
    }

    "converts the required properties" {
        // Arrange
        val json = """{ "type": "object", "required": ["id", "name"] }"""

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.required shouldContainExactly listOf("id", "name")
    }

    "converts enum values" {
        // Arrange
        val json = """{ "type": "string", "enum": ["A", "B", "C"] }"""

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.enum shouldContainExactly listOf("A", "B", "C")
    }

    "converts a const value" {
        // Arrange
        val json = """{ "type": "string", "const": "fixed" }"""

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(json)

        // Assert
        schema.const shouldBe "fixed"
    }

    "converts a json node as well as a json string" {
        // Arrange
        val json = """{ "type": "string", "format": "uuid" }"""
        val node = ObjectMapper().readTree(json)

        // Act
        val schema = JsonToOpenApiSchemaConverter().toSchema(node)

        // Assert
        schema.type shouldBe "string"
        schema.format shouldBe "uuid"
    }

    "rejects definitions" {
        // Arrange
        val json = """{ "type": "object", "${'$'}defs": { "Pet": { "type": "object" } } }"""

        // Act
        val failure = shouldThrow<UnsupportedOperationException> { JsonToOpenApiSchemaConverter().toSchema(json) }

        // Assert
        failure.message shouldBe "'\"defs' in json-schema are not supported"
    }

    "rejects references" {
        // Arrange
        val json = """{ "${'$'}ref": "#/${'$'}defs/Pet" }"""

        // Act
        val failure = shouldThrow<UnsupportedOperationException> { JsonToOpenApiSchemaConverter().toSchema(json) }

        // Assert
        failure.message shouldBe "'\"refs' in json-schema are not supported"
    }

    "rejects references in nested schemas" {
        // Arrange
        val json = """{ "type": "array", "items": { "${'$'}ref": "#/${'$'}defs/Pet" } }"""

        // Act & Assert
        shouldThrow<UnsupportedOperationException> { JsonToOpenApiSchemaConverter().toSchema(json) }
    }

    "rejects malformed json" {
        // Arrange
        val json = """{ "type": """

        // Act & Assert
        shouldThrow<Exception> { JsonToOpenApiSchemaConverter().toSchema(json) }
    }

})
