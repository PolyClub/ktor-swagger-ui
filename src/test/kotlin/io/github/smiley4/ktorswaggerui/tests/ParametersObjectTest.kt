package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.github.smiley4.ktorswaggerui.dsl.OpenApiRequest
import io.github.smiley4.ktorswaggerui.specbuilder.OApiParametersBuilder
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.swagger.v3.oas.models.parameters.Parameter

class ParametersObjectTest : StringSpec({

    "maps the location of query, header and path parameters" {
        // Arrange
        val request = OpenApiRequest().apply {
            queryParameter<String>("q")
            headerParameter<String>("h")
            pathParameter<String>("p")
        }

        // Act
        val parameters = build(request)

        // Assert
        parameters.map { it.name to it.`in` } shouldContainExactly listOf(
            "q" to "query",
            "h" to "header",
            "p" to "path",
        )
    }

    "path parameters are required by default" {
        // Arrange
        val request = OpenApiRequest().apply { pathParameter<String>("id") }

        // Act
        val parameter = build(request).single()

        // Assert
        parameter.required shouldBe true
    }

    "path parameters can be marked as not required explicitly" {
        // Arrange
        val request = OpenApiRequest().apply { pathParameter<String>("id") { required = false } }

        // Act
        val parameter = build(request).single()

        // Assert
        parameter.required shouldBe false
    }

    "query parameters have no required flag by default" {
        // Arrange
        val request = OpenApiRequest().apply { queryParameter<String>("q") }

        // Act
        val parameter = build(request).single()

        // Assert
        parameter.required.shouldBeNull()
    }

    "maps the schema type of the parameter" {
        // Arrange
        val request = OpenApiRequest().apply {
            queryParameter<Int>("count")
            queryParameter<Boolean>("flag")
            queryParameter<String>("text")
        }

        // Act
        val parameters = build(request)

        // Assert
        parameters.map { it.schema.type } shouldContainExactly listOf("integer", "boolean", "string")
    }

    "maps the descriptive attributes" {
        // Arrange
        val request = OpenApiRequest().apply {
            queryParameter<String>("q") {
                description = "search text"
                required = true
                deprecated = true
                allowEmptyValue = true
                allowReserved = true
            }
        }

        // Act
        val parameter = build(request).single()

        // Assert
        parameter.description shouldBe "search text"
        parameter.required shouldBe true
        parameter.deprecated shouldBe true
        parameter.allowEmptyValue shouldBe true
        parameter.allowReserved shouldBe true
    }

    "maps the explode flag" {
        // Arrange
        val request = OpenApiRequest().apply { queryParameter<List<String>>("ids") { explode = true } }

        // Act
        val parameter = build(request).single()

        // Assert
        parameter.explode shouldBe true
        parameter.example.shouldBeNull()
    }

    "marks a catch-all path parameter with the path format" {
        // Arrange
        val request = OpenApiRequest().apply { pathParameter<String>("...") }

        // Act
        val parameter = build(request).single()

        // Assert
        parameter.schema.format shouldBe "path"
    }

    "other parameters have no schema format" {
        // Arrange
        val request = OpenApiRequest().apply { pathParameter<String>("id") }

        // Act
        val parameter = build(request).single()

        // Assert
        parameter.schema.format.shouldBeNull()
    }

    "builds no parameters for an empty request" {
        // Arrange
        val request = OpenApiRequest()

        // Act
        val parameters = build(request)

        // Assert
        parameters shouldBe emptyList()
    }

}) {

    companion object {

        private fun build(request: OpenApiRequest): List<Parameter> =
            OApiParametersBuilder().build(request.getParameters(), SwaggerUIPluginConfig())

    }
}
