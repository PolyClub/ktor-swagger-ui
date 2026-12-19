package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.dsl.get
import io.github.smiley4.ktorswaggerui.dsl.post
import io.github.smiley4.ktorswaggerui.dsl.route
import io.github.smiley4.ktorswaggerui.specbuilder.RouteCollector
import io.github.smiley4.ktorswaggerui.specbuilder.RouteMeta
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.basic
import io.ktor.server.routing.Route
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication

class RouteCollectorTest : StringSpec({

    "collects the method and path of every route" {
        // Arrange
        val setup: Route.() -> Unit = {
            get("hello") { }
            post("items") { }
        }

        // Act
        val routes = collect(setup)

        // Assert
        routes.map { it.method to it.path } shouldContainExactlyInAnyOrder listOf(
            HttpMethod.Get to "/hello",
            HttpMethod.Post to "/items",
        )
    }

    "joins the path of nested routes" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api") {
                route("v1") {
                    get("users") { }
                    get("users/{id}") { }
                }
            }
        }

        // Act
        val routes = collect(setup)

        // Assert
        routes.map { it.path } shouldContainExactlyInAnyOrder listOf("/api/v1/users", "/api/v1/users/{id}")
    }

    "does not collect intermediate routes without a method" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api") {
                route("v1") {
                    get("users") { }
                }
            }
        }

        // Act
        val routes = collect(setup)

        // Assert
        routes shouldHaveSize 1
    }

    "marks routes inside an authenticate block as protected" {
        // Arrange
        val setup: Route.() -> Unit = {
            get("open") { }
            authenticate("auth") {
                get("secret") { }
                route("nested") {
                    get("deep") { }
                }
            }
        }

        // Act
        val routes = collect(setup)

        // Assert
        routes.associate { it.path to it.protected } shouldBe mapOf(
            "/open" to false,
            "/secret" to true,
            "/nested/deep" to true,
        )
    }

    "merges the documentation of a route with the one of its parents" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api", {
                tags = listOf("parent")
                summary = "parent summary"
                description = "parent description"
                operationId = "parentOperation"
                securitySchemeName = "parentScheme"
                deprecated = true
            }) {
                get("items", {
                    tags = listOf("child")
                    summary = "child summary"
                }) { }
            }
        }

        // Act
        val documentation = collect(setup).single().documentation

        // Assert
        documentation.tags shouldContainExactly listOf("child", "parent")
        documentation.summary shouldBe "child summary"
        documentation.description shouldBe "parent description"
        documentation.operationId shouldBe "parentOperation"
        documentation.securitySchemeName shouldBe "parentScheme"
        documentation.deprecated shouldBe true
    }

    "keeps the documentation of the route over the one of its parents" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api", {
                operationId = "parentOperation"
                deprecated = true
            }) {
                get("items", {
                    operationId = "childOperation"
                    deprecated = false
                }) { }
            }
        }

        // Act
        val documentation = collect(setup).single().documentation

        // Assert
        documentation.operationId shouldBe "childOperation"
        documentation.deprecated shouldBe false
    }

    "collects the request parameters of the route and its parents" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api", {
                request { headerParameter<String>("X-Parent") }
            }) {
                get("items", {
                    request { queryParameter<Int>("child") }
                }) { }
            }
        }

        // Act
        val parameters = collect(setup).single().documentation.getRequest().getParameters()

        // Assert
        parameters.map { it.name } shouldContainExactly listOf("child", "X-Parent")
    }

    "inherits the request body of the parent when the route has none" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api", {
                request { body<String> { description = "parent body" } }
            }) {
                get("items") { }
            }
        }

        // Act
        val body = collect(setup).single().documentation.getRequest().getBody()

        // Assert
        body?.description shouldBe "parent body"
    }

    "prefers the request body of the route over the one of its parents" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api", {
                request { body<String> { description = "parent body" } }
            }) {
                post("items", {
                    request { body<String> { description = "child body" } }
                }) { }
            }
        }

        // Act
        val body = collect(setup).single().documentation.getRequest().getBody()

        // Assert
        body?.description shouldBe "child body"
    }

    "has no request body when neither the route nor its parents define one" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api") {
                get("items") { }
            }
        }

        // Act
        val body = collect(setup).single().documentation.getRequest().getBody()

        // Assert
        body.shouldBeNull()
    }

    "merges responses and lets the route override the ones of its parents" {
        // Arrange
        val setup: Route.() -> Unit = {
            route("api", {
                response {
                    HttpStatusCode.OK to { description = "parent ok" }
                    HttpStatusCode.NotFound to { description = "parent missing" }
                }
            }) {
                get("items", {
                    response {
                        HttpStatusCode.OK to { description = "child ok" }
                    }
                }) { }
            }
        }

        // Act
        val responses = collect(setup).single().documentation.getResponses().getResponses()

        // Assert
        responses.associate { it.statusCode to it.description } shouldBe mapOf(
            "200" to "child ok",
            "404" to "parent missing",
        )
    }

}) {

    companion object {

        private suspend fun collect(setup: Route.() -> Unit): List<RouteMeta> {
            var collected = emptyList<RouteMeta>()
            testApplication {
                application {
                    install(Authentication) {
                        basic("auth") { validate { null } }
                    }
                    routing(setup)
                    collected = RouteCollector().collectRoutes(this).toList()
                }
                startApplication()
            }
            return collected
        }

    }
}
