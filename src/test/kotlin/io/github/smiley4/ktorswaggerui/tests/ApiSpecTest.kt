package io.github.smiley4.ktorswaggerui.tests

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import io.github.smiley4.ktorswaggerui.SwaggerUI
import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.github.smiley4.ktorswaggerui.dsl.AuthScheme
import io.github.smiley4.ktorswaggerui.dsl.AuthType
import io.github.smiley4.ktorswaggerui.dsl.get
import io.github.smiley4.ktorswaggerui.dsl.post
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.basic
import io.ktor.server.routing.Route
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.ktor.server.webjars.Webjars

class ApiSpecTest : StringSpec({

    "spec contains the configured info, servers and tags" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {
            info {
                title = "Pet API"
                version = "1.2.3"
                description = "All about pets"
            }
            server {
                url = "https://api.example.com"
                description = "production"
            }
            tag("pets") { description = "everything about pets" }
        }

        // Act
        val spec = fetchSpec(config, {})

        // Assert
        spec["info"]["title"].asText() shouldBe "Pet API"
        spec["info"]["version"].asText() shouldBe "1.2.3"
        spec["info"]["description"].asText() shouldBe "All about pets"
        spec["servers"][0]["url"].asText() shouldBe "https://api.example.com"
        spec["tags"][0]["name"].asText() shouldBe "pets"
        spec["tags"][0]["description"].asText() shouldBe "everything about pets"
    }

    "spec contains the documented routes" {
        // Arrange
        val routes: Route.() -> Unit = {
            get("hello", {
                summary = "Say hello"
                operationId = "hello"
                response { HttpStatusCode.OK to { description = "greeting" } }
            }) { }
            post("items", { summary = "Create an item" }) { }
        }

        // Act
        val spec = fetchSpec({}, routes)

        // Assert
        spec["paths"]["/hello"]["get"]["summary"].asText() shouldBe "Say hello"
        spec["paths"]["/hello"]["get"]["operationId"].asText() shouldBe "hello"
        spec["paths"]["/hello"]["get"]["responses"]["200"]["description"].asText() shouldBe "greeting"
        spec["paths"]["/items"]["post"]["summary"].asText() shouldBe "Create an item"
    }

    "spec does not contain the routes of the swagger ui" {
        // Arrange
        val routes: Route.() -> Unit = { get("hello") { } }

        // Act
        val spec = fetchSpec({}, routes)

        // Assert
        spec["paths"].fieldNames().asSequence().toList() shouldContainExactlyInAnyOrder listOf("/hello")
    }

    "spec does not contain the routes of a custom swagger ui" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = { swagger { swaggerUrl = "docs" } }
        val routes: Route.() -> Unit = { get("hello") { } }

        // Act
        val spec = fetchSpec(config, routes, "/docs/api.json")

        // Assert
        spec["paths"].fieldNames().asSequence().toList() shouldContainExactlyInAnyOrder listOf("/hello")
    }

    "spec respects the path filter" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {
            pathFilter = { _, url -> url.firstOrNull() != "internal" }
        }
        val routes: Route.() -> Unit = {
            get("public") { }
            get("internal/stats") { }
        }

        // Act
        val spec = fetchSpec(config, routes)

        // Assert
        spec["paths"].fieldNames().asSequence().toList() shouldContainExactlyInAnyOrder listOf("/public")
    }

    "spec marks protected routes with the security scheme" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = {
            defaultSecuritySchemeName = "basic-auth"
            securityScheme("basic-auth") {
                type = AuthType.HTTP
                scheme = AuthScheme.BASIC
            }
        }
        val routes: Route.() -> Unit = {
            get("open") { }
            authenticate("auth") { get("secret") { } }
        }

        // Act
        val spec = fetchSpec(config, routes)

        // Assert
        spec["components"]["securitySchemes"]["basic-auth"]["scheme"].asText() shouldBe "Basic"
        spec.path("paths").path("/open").path("get").path("security").isMissingNode shouldBe true
        spec["paths"]["/secret"]["get"]["security"][0]["basic-auth"].isArray shouldBe true
    }

    "spec puts schemas in the components when requested" {
        // Arrange
        val config: SwaggerUIPluginConfig.() -> Unit = { schemasInComponentSection = true }
        val routes: Route.() -> Unit = {
            post("pets", {
                request { body<Pet>() }
            }) { }
        }

        // Act
        val spec = fetchSpec(config, routes)

        // Assert
        spec["components"]["schemas"]["Pet"]["type"].asText() shouldBe "object"
        spec["paths"]["/pets"]["post"]["requestBody"]["content"]["application/json"]["schema"]["\$ref"].asText() shouldBe
                "#/components/schemas/Pet"
    }

    "spec inlines schemas by default" {
        // Arrange
        val routes: Route.() -> Unit = {
            post("pets", {
                request { body<Pet>() }
            }) { }
        }

        // Act
        val spec = fetchSpec({}, routes)

        // Assert
        spec["paths"]["/pets"]["post"]["requestBody"]["content"]["application/json"]["schema"]["type"].asText() shouldBe "object"
    }

    "spec is available before any request to the api" {
        // Arrange
        val routes: Route.() -> Unit = { get("late") { } }

        // Act
        val spec = fetchSpec({}, routes)

        // Assert
        spec["paths"]["/late"].isMissingNode shouldBe false
    }

    "plugin works when webjars is already installed" {
        // Arrange
        var status = HttpStatusCode.InternalServerError

        // Act
        testApplication {
            application {
                install(Webjars)
                install(SwaggerUI)
            }
            status = client.get("/swagger-ui/index.html").status
        }

        // Assert
        status shouldBe HttpStatusCode.OK
    }

    "spec of an application without routes has no paths" {
        // Arrange
        val routes: Route.() -> Unit = {}

        // Act
        val spec = fetchSpec({}, routes)

        // Assert
        spec["paths"].size() shouldBe 0
    }

}) {

    companion object {

        data class Pet(val name: String, val age: Int)

        private suspend fun fetchSpec(
            config: SwaggerUIPluginConfig.() -> Unit,
            routes: Route.() -> Unit,
            url: String = "/swagger-ui/api.json"
        ): JsonNode {
            var json = ""
            testApplication {
                application {
                    install(Authentication) { basic("auth") { validate { null } } }
                    install(SwaggerUI) { config() }
                    routing(routes)
                }
                json = client.get(url).bodyAsText()
            }
            return ObjectMapper().readTree(json)
        }

    }
}
