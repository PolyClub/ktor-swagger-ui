package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.SwaggerUI
import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.github.smiley4.ktorswaggerui.dsl.SwaggerUiSort
import io.github.smiley4.ktorswaggerui.dsl.SwaggerUiSyntaxHighlight
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotBeEmpty
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.application.install
import io.ktor.server.testing.testApplication

class SwaggerControllerTest : StringSpec({

    "initializer is served as javascript" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val response = get("/swagger-ui/swagger-initializer.js", config)

        // Assert
        response.status shouldBe HttpStatusCode.OK
        response.contentType()?.withoutParameters() shouldBe ContentType.Application.JavaScript
    }

    "initializer points to the api spec" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val script = initializer(config)

        // Assert
        script shouldContain "url: \"/swagger-ui/api.json\""
    }

    "initializer uses the defaults when nothing is configured" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val script = initializer(config)

        // Assert
        script shouldContain "validatorUrl: false"
        script shouldContain "displayOperationId: false"
        script shouldContain "filter: false"
        script shouldContain "operationsSorter: undefined"
        script shouldContain "syntaxHighlight: { theme: \"agate\" }"
    }

    "initializer uses the configured spec validator" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {
            swagger { specValidator("https://validator.example.com/validate") }
        }

        // Act
        val script = initializer(config)

        // Assert
        script shouldContain "validatorUrl: \"https://validator.example.com/validate\""
    }

    "initializer uses the online spec validator" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {
            swagger { onlineSpecValidator() }
        }

        // Act
        val script = initializer(config)

        // Assert
        script shouldContain "validatorUrl: \"https://validator.swagger.io/validator\""
    }

    "initializer disables the spec validator again" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {
            swagger {
                onlineSpecValidator()
                disableSpecValidator()
            }
        }

        // Act
        val script = initializer(config)

        // Assert
        script shouldContain "validatorUrl: false"
    }

    "initializer reflects the display options" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {
            swagger {
                displayOperationId = true
                showTagFilterInput = true
            }
        }

        // Act
        val script = initializer(config)

        // Assert
        script shouldContain "displayOperationId: true"
        script shouldContain "filter: true"
    }

    "initializer reflects the sort order" {
        // Arrange
        val expected = mapOf(
            SwaggerUiSort.ALPHANUMERICALLY to "operationsSorter: \"alpha\"",
            SwaggerUiSort.HTTP_METHOD to "operationsSorter: \"method\"",
            SwaggerUiSort.NONE to "operationsSorter: undefined",
        )

        expected.forEach { (sort, line) ->
            // Act
            val script = initializer { swagger { this.sort = sort } }

            // Assert
            script shouldContain line
        }
    }

    "initializer reflects the syntax highlight theme" {
        // Arrange
        val theme = SwaggerUiSyntaxHighlight.MONOKAI

        // Act
        val script = initializer { swagger { syntaxHighlight = theme } }

        // Assert
        script shouldContain "syntaxHighlight: { theme: \"monokai\" }"
    }

    "serves static html resources" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val response = get("/swagger-ui/index.html", config)

        // Assert
        response.status shouldBe HttpStatusCode.OK
        response.contentType()?.withoutParameters() shouldBe ContentType.Text.Html
    }

    "serves static css resources" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val response = get("/swagger-ui/swagger-ui.css", config)

        // Assert
        response.status shouldBe HttpStatusCode.OK
        response.contentType()?.withoutParameters() shouldBe ContentType.Text.CSS
    }

    "serves static javascript resources" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val response = get("/swagger-ui/swagger-ui-bundle.js", config)

        // Assert
        response.status shouldBe HttpStatusCode.OK
        response.contentType()?.withoutParameters() shouldBe ContentType.Application.JavaScript
    }

    "serves static image resources" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val response = get("/swagger-ui/favicon-32x32.png", config)

        // Assert
        response.status shouldBe HttpStatusCode.OK
        response.contentType()?.withoutParameters() shouldBe ContentType.Image.PNG
    }

    "static resources are not empty" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val body = get("/swagger-ui/swagger-ui.css", config).bodyAsText()

        // Assert
        body.shouldNotBeEmpty()
    }

    "unknown resources are not found" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val response = get("/swagger-ui/does-not-exist.js", config)

        // Assert
        response.status shouldBe HttpStatusCode.NotFound
        response.bodyAsText() shouldBe "does-not-exist.js could not be found"
    }

}) {

    companion object {

        private suspend fun get(url: String, config: SwaggerUIPluginConfig.() -> Unit): HttpResponse {
            lateinit var response: HttpResponse
            testApplication {
                application { install(SwaggerUI) { config() } }
                response = client.get(url)
                response.readBytes()
            }
            return response
        }

        private suspend fun initializer(config: SwaggerUIPluginConfig.() -> Unit): String {
            var body = ""
            testApplication {
                application { install(SwaggerUI) { config() } }
                body = client.get("/swagger-ui/swagger-initializer.js").bodyAsText()
            }
            return body
        }

    }
}
