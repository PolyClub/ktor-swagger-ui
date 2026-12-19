package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.github.smiley4.ktorswaggerui.dsl.OpenApiRequest
import io.github.smiley4.ktorswaggerui.specbuilder.ComponentsContext
import io.github.smiley4.ktorswaggerui.specbuilder.OApiRequestBodyBuilder
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.ContentType
import io.swagger.v3.oas.models.parameters.RequestBody

class RequestBodyObjectTest : StringSpec({

    "typed body is required by default" {
        // Arrange
        val request = OpenApiRequest().apply { body<String>() }

        // Act
        val body = build(request)

        // Assert
        body.required shouldBe true
    }

    "typed body can be marked as optional" {
        // Arrange
        val request = OpenApiRequest().apply { body<String> { required = false } }

        // Act
        val body = build(request)

        // Assert
        body.required shouldBe false
    }

    "untyped body has no required flag by default" {
        // Arrange
        val request = OpenApiRequest().apply { body { description = "raw" } }

        // Act
        val body = build(request)

        // Assert
        body.required.shouldBeNull()
        body.description shouldBe "raw"
    }

    "maps the description" {
        // Arrange
        val request = OpenApiRequest().apply { body<String> { description = "the payload" } }

        // Act
        val body = build(request)

        // Assert
        body.description shouldBe "the payload"
    }

    "builds the content of a typed body" {
        // Arrange
        val request = OpenApiRequest().apply { body<String>() }

        // Act
        val body = build(request)

        // Assert
        body.content.keys shouldContainExactly listOf("text/plain")
        body.content["text/plain"]!!.schema.type shouldBe "string"
    }

    "builds the content of an untyped body as binary data" {
        // Arrange
        val request = OpenApiRequest().apply { body { mediaType(ContentType.Application.OctetStream) } }

        // Act
        val body = build(request)

        // Assert
        val schema = body.content["application/octet-stream"]!!.schema
        schema.type shouldBe "string"
        schema.format shouldBe "binary"
    }

    "builds the content of a multipart body" {
        // Arrange
        val request = OpenApiRequest().apply {
            multipartBody {
                part<String>("title")
            }
        }

        // Act
        val body = build(request)

        // Assert
        body.content.keys shouldContainExactly listOf("multipart/form-data")
    }

    "multipart part with a custom schema is part of the schema" {
        // Arrange
        val config = SwaggerUIPluginConfig().apply {
            schemas { json("meta-schema") { """{ "type": "object" }""" } }
        }
        val request = OpenApiRequest().apply {
            multipartBody {
                part<String>("title")
                part("meta", "meta-schema")
            }
        }

        // Act
        val body = build(request, config)

        // Assert
        val properties = body.content["multipart/form-data"]!!.schema.properties
        properties.keys.toList() shouldContainExactly listOf("title", "meta")
        properties["meta"]!!.type shouldBe "object"
    }

}) {

    companion object {

        private fun build(request: OpenApiRequest, config: SwaggerUIPluginConfig = SwaggerUIPluginConfig()): RequestBody =
            OApiRequestBodyBuilder().build(request.getBody()!!, ComponentsContext.NOOP, config)

    }
}
