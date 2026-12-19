package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.CapturedType
import io.github.smiley4.ktorswaggerui.captureType
import io.github.smiley4.ktorswaggerui.dsl.CustomJsonSchema
import io.github.smiley4.ktorswaggerui.dsl.CustomOpenApiSchema
import io.github.smiley4.ktorswaggerui.dsl.CustomSchemas
import io.github.smiley4.ktorswaggerui.dsl.DocumentedRouteSelector
import io.github.smiley4.ktorswaggerui.dsl.OpenApiMultipartBody
import io.github.smiley4.ktorswaggerui.dsl.OpenApiRequest
import io.github.smiley4.ktorswaggerui.dsl.OpenApiRequestParameter
import io.github.smiley4.ktorswaggerui.dsl.OpenApiRoute
import io.github.smiley4.ktorswaggerui.dsl.OpenApiSimpleBody
import io.github.smiley4.ktorswaggerui.dsl.RemoteSchema
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.http.ContentType
import io.swagger.v3.oas.models.media.Schema
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSerializationApi::class)
class DslTest : StringSpec({

    "captured type keeps the kotlin type" {
        // Arrange
        val expected = String::class

        // Act
        val captured = captureType<String>()

        // Assert
        captured.kType?.classifier shouldBe expected
    }

    "captured type of a built-in type has a descriptor" {
        // Arrange
        val serialName = "kotlin.String"

        // Act
        val captured = captureType<String>()

        // Assert
        captured.descriptor?.serialName shouldBe serialName
    }

    "captured type of a non-serializable class has no descriptor" {
        // Arrange
        class NotSerializable

        // Act
        val captured = captureType<NotSerializable>()

        // Assert
        captured.descriptor.shouldBeNull()
        captured.kType.shouldNotBeNull()
    }

    "captured type parameter resolves the type argument" {
        // Arrange
        val captured = captureType<List<String>>()

        // Act
        val parameter = captured.parameter(0)

        // Assert
        parameter.kType?.classifier shouldBe String::class
        parameter.descriptor?.serialName shouldBe "kotlin.String"
    }

    "captured type parameter without a descriptor has no descriptor" {
        // Arrange
        val captured = CapturedType(captureType<List<String>>().kType, null)

        // Act
        val parameter = captured.parameter(0)

        // Assert
        parameter.descriptor.shouldBeNull()
        parameter.kType?.classifier shouldBe String::class
    }

    "documented route selector is invisible in the route string by default" {
        // Arrange
        val selector = DocumentedRouteSelector(OpenApiRoute())

        // Act
        val text = selector.toString()

        // Assert
        text shouldBe ""
    }

    "documented route selector can be included in the route string" {
        // Arrange
        val selector = DocumentedRouteSelector(OpenApiRoute())
        DocumentedRouteSelector.setIncludeDocumentedRouteInRouteToString(true)

        try {
            // Act
            val text = selector.toString()

            // Assert
            text.shouldNotBeEmpty()
        } finally {
            DocumentedRouteSelector.setIncludeDocumentedRouteInRouteToString(false)
        }
    }

    "request collects parameters of every location in order" {
        // Arrange
        val request = OpenApiRequest()

        // Act
        request.pathParameter<String>("p")
        request.queryParameter<String>("q")
        request.headerParameter<String>("h")

        // Assert
        request.getParameters().map { it.name to it.location } shouldContainExactly listOf(
            "p" to OpenApiRequestParameter.Location.PATH,
            "q" to OpenApiRequestParameter.Location.QUERY,
            "h" to OpenApiRequestParameter.Location.HEADER,
        )
    }

    "request has no body by default" {
        // Arrange
        val request = OpenApiRequest()

        // Act
        val body = request.getBody()

        // Assert
        body.shouldBeNull()
    }

    "request body with a custom schema id has no type" {
        // Arrange
        val request = OpenApiRequest()

        // Act
        request.body("custom-id")

        // Assert
        val body = request.getBody().shouldBeInstanceOf<OpenApiSimpleBody>()
        body.customSchemaId shouldBe "custom-id"
        body.type.shouldBeNull()
    }

    "request multipart body replaces a previous simple body" {
        // Arrange
        val request = OpenApiRequest().apply { body<String>() }

        // Act
        request.multipartBody { part<String>("file") }

        // Assert
        request.getBody().shouldBeInstanceOf<OpenApiMultipartBody>()
    }

    "request body can be removed" {
        // Arrange
        val request = OpenApiRequest().apply { body<String>() }

        // Act
        request.setBody(null)

        // Assert
        request.getBody().shouldBeNull()
    }

    "simple body collects its media types and examples" {
        // Arrange
        val body = OpenApiSimpleBody(captureType<String>())

        // Act
        body.mediaType(ContentType.Application.Json)
        body.mediaType(ContentType.Text.Plain)
        body.mediaType(ContentType.Application.Json)
        body.example("first", "one")
        body.example("second", "two") { summary = "second example" }

        // Assert
        body.getMediaTypes() shouldBe setOf(ContentType.Application.Json, ContentType.Text.Plain)
        body.getExamples().keys.toList() shouldContainExactly listOf("first", "second")
        body.getExamples()["second"]?.summary shouldBe "second example"
    }

    "simple body serializes an example" {
        // Arrange
        val body = OpenApiSimpleBody(captureType<List<Int>>())

        // Act
        body.serializedExample("numbers", listOf(1, 2), Json)

        // Assert
        body.getExamples()["numbers"]?.value shouldBe "[1,2]"
    }

    "multipart body collects its parts in order" {
        // Arrange
        val body = OpenApiMultipartBody()

        // Act
        body.part<String>("title")
        body.part<Int>("count") { mediaTypes = listOf(ContentType.Text.Plain) }
        body.part("meta", "custom-id")

        // Assert
        body.getParts().map { it.name } shouldContainExactly listOf("title", "count", "meta")
        body.getParts()[1].mediaTypes shouldContainExactly listOf(ContentType.Text.Plain)
        body.getParts()[2].customSchemaId shouldBe "custom-id"
        body.getParts()[2].type.shouldBeNull()
    }

    "multipart part collects its headers" {
        // Arrange
        val body = OpenApiMultipartBody()

        // Act
        body.part<String>("file") { header<String>("X-Checksum") { description = "sha" } }

        // Assert
        body.getParts().single().getHeaders()["X-Checksum"]?.description shouldBe "sha"
    }

    "custom schemas return nothing for an unknown id" {
        // Arrange
        val schemas = CustomSchemas()

        // Act
        val schema = schemas.getSchema("unknown")

        // Assert
        schema.shouldBeNull()
    }

    "custom schemas keep the kind of schema they were defined with" {
        // Arrange
        val schemas = CustomSchemas()

        // Act
        schemas.json("json") { "{}" }
        schemas.openApi("openapi") { Schema() }
        schemas.remote("remote", "https://example.com/schema.json")

        // Assert
        schemas.getSchema("json").shouldBeInstanceOf<CustomJsonSchema>().provider() shouldBe "{}"
        schemas.getSchema("openapi").shouldBeInstanceOf<CustomOpenApiSchema>()
        schemas.getSchema("remote").shouldBeInstanceOf<RemoteSchema>().url shouldBe "https://example.com/schema.json"
    }

    "custom schema defined twice keeps the last one" {
        // Arrange
        val schemas = CustomSchemas()

        // Act
        schemas.json("id") { "first" }
        schemas.json("id") { "second" }

        // Assert
        schemas.getSchema("id").shouldBeInstanceOf<CustomJsonSchema>().provider() shouldBe "second"
    }

    "custom json schema builder can be set" {
        // Arrange
        val schemas = CustomSchemas()

        // Act
        schemas.jsonSchemaBuilder { type -> if (type.kType?.classifier == String::class) "{}" else null }

        // Assert
        val builder = schemas.getJsonSchemaBuilder().shouldNotBeNull()
        builder(captureType<String>()) shouldBe "{}"
        builder(captureType<Int>()).shouldBeNull()
    }

})
