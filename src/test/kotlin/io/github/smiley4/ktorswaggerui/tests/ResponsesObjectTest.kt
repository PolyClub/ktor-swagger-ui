package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.github.smiley4.ktorswaggerui.captureType
import io.github.smiley4.ktorswaggerui.dsl.OpenApiHeader
import io.github.smiley4.ktorswaggerui.dsl.OpenApiResponses
import io.github.smiley4.ktorswaggerui.specbuilder.ComponentsContext
import io.github.smiley4.ktorswaggerui.specbuilder.OApiHeaderBuilder
import io.github.smiley4.ktorswaggerui.specbuilder.OApiResponsesBuilder
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpStatusCode
import io.swagger.v3.oas.models.responses.ApiResponse

class ResponsesObjectTest : StringSpec({

    "builds a response for every status code" {
        // Arrange
        val responses = OpenApiResponses().apply {
            HttpStatusCode.OK to { description = "ok" }
            HttpStatusCode.NotFound to { description = "missing" }
        }

        // Act
        val built = build(responses)

        // Assert
        built.map { it.first to it.second.description } shouldContainExactly listOf(
            "200" to "ok",
            "404" to "missing",
        )
    }

    "builds the default response" {
        // Arrange
        val responses = OpenApiResponses().apply {
            default { description = "fallback" }
        }

        // Act
        val built = build(responses)

        // Assert
        built.map { it.first to it.second.description } shouldContainExactly listOf("default" to "fallback")
    }

    "response without a body has no content" {
        // Arrange
        val responses = OpenApiResponses().apply { HttpStatusCode.NoContent to { description = "empty" } }

        // Act
        val response = build(responses).single().second

        // Assert
        response.content.shouldBeNull()
    }

    "response with a body has content" {
        // Arrange
        val responses = OpenApiResponses().apply {
            HttpStatusCode.OK to { body<String> { description = "text" } }
        }

        // Act
        val response = build(responses).single().second

        // Assert
        response.content.shouldNotBeNull()
        response.content.keys shouldContainExactly listOf("text/plain")
    }

    "response without headers has an empty header map" {
        // Arrange
        val responses = OpenApiResponses().apply { HttpStatusCode.OK to { description = "ok" } }

        // Act
        val response = build(responses).single().second

        // Assert
        response.headers.shouldBeEmpty()
    }

    "response headers are built with their schema" {
        // Arrange
        val responses = OpenApiResponses().apply {
            HttpStatusCode.OK to {
                header<Int>("X-Rate-Limit") {
                    description = "requests left"
                    required = true
                    deprecated = true
                }
            }
        }

        // Act
        val header = build(responses).single().second.headers["X-Rate-Limit"]

        // Assert
        header.shouldNotBeNull()
        header.description shouldBe "requests left"
        header.required shouldBe true
        header.deprecated shouldBe true
        header.schema.type shouldBe "integer"
    }

    "adding a response for a known status code replaces it" {
        // Arrange
        val responses = OpenApiResponses().apply {
            HttpStatusCode.OK to { description = "first" }
            addResponse(io.github.smiley4.ktorswaggerui.dsl.OpenApiResponse("200").apply { description = "second" })
        }

        // Act
        val built = build(responses)

        // Assert
        built.map { it.second.description } shouldContainExactly listOf("second")
    }

    "header without a type has no schema" {
        // Arrange
        val header = OpenApiHeader().apply { description = "untyped" }

        // Act
        val built = OApiHeaderBuilder().build(header, SwaggerUIPluginConfig())

        // Assert
        built.description shouldBe "untyped"
        built.schema.shouldBeNull()
    }

    "header with a type has a schema" {
        // Arrange
        val header = OpenApiHeader().apply { type = captureType<String>() }

        // Act
        val built = OApiHeaderBuilder().build(header, SwaggerUIPluginConfig())

        // Assert
        built.schema.type shouldBe "string"
    }

}) {

    companion object {

        private fun build(responses: OpenApiResponses): List<Pair<String, ApiResponse>> =
            OApiResponsesBuilder().build(responses.getResponses(), ComponentsContext.NOOP, SwaggerUIPluginConfig())

    }
}
