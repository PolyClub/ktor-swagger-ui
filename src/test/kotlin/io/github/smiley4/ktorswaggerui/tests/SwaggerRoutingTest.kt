package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.SwaggerUI
import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.testing.testApplication

class SwaggerRoutingTest : StringSpec({

    "api spec url uses the default swagger url" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val script = initializer(config = config)

        // Assert
        script shouldContain "url: \"/swagger-ui/api.json\""
    }

    "api spec url drops a leading slash of the swagger url" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = { swagger { swaggerUrl = "/docs" } }

        // Act
        val script = initializer("/docs/swagger-initializer.js", config = config)

        // Assert
        script shouldContain "url: \"/docs/api.json\""
    }

    "api spec url supports a nested swagger url" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = { swagger { swaggerUrl = "internal/docs" } }

        // Act
        val script = initializer("/internal/docs/swagger-initializer.js", config = config)

        // Assert
        script shouldContain "url: \"/internal/docs/api.json\""
    }

    "api spec url is prefixed with the configured root path" {
        // Arrange
        val rootPath = "/gateway"

        // Act
        val script = initializer(rootPath = rootPath) {}

        // Assert
        script shouldContain "url: \"/gateway/swagger-ui/api.json\""
    }

    "api spec url drops the slashes of the configured root path" {
        // Arrange
        val rootPath = "/gateway/"

        // Act
        val script = initializer(rootPath = rootPath) {}

        // Assert
        script shouldContain "url: \"/gateway/swagger-ui/api.json\""
    }

    "swagger url redirects to the index page" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val response = getWithoutRedirect("/swagger-ui", config)

        // Assert
        response.status shouldBe HttpStatusCode.Found
        response.headers[HttpHeaders.Location] shouldBe "swagger-ui/index.html"
    }

    "swagger url with a leading slash redirects to an absolute index page" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = { swagger { swaggerUrl = "/docs" } }

        // Act
        val response = getWithoutRedirect("/docs", config)

        // Assert
        response.status shouldBe HttpStatusCode.Found
        response.headers[HttpHeaders.Location] shouldBe "/docs/index.html"
    }

    "root redirects to the index page when forwarding the root" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = { swagger { forwardRoot = true } }

        // Act
        val response = getWithoutRedirect("/", config)

        // Assert
        response.status shouldBe HttpStatusCode.Found
        response.headers[HttpHeaders.Location] shouldBe "swagger-ui/index.html"
    }

    "root is not registered when not forwarding the root" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {}

        // Act
        val response = getWithoutRedirect("/", config)

        // Assert
        response.status shouldBe HttpStatusCode.NotFound
    }

}) {

    companion object {

        private suspend fun initializer(
            url: String = "/swagger-ui/swagger-initializer.js",
            rootPath: String? = null,
            config: SwaggerUIPluginConfig.() -> Unit
        ): String {
            var body = ""
            testApplication {
                if (rootPath != null) {
                    environment { this.config = MapApplicationConfig("ktor.deployment.rootPath" to rootPath) }
                }
                application { install(SwaggerUI) { config() } }
                body = client.get(url).bodyAsText()
            }
            return body
        }

        private suspend fun getWithoutRedirect(url: String, config: SwaggerUIPluginConfig.() -> Unit): HttpResponse {
            lateinit var response: HttpResponse
            testApplication {
                application { install(SwaggerUI) { config() } }
                response = createClient { followRedirects = false }.get(url)
                response.bodyAsText()
            }
            return response
        }

    }
}
