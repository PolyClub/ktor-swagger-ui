package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.github.smiley4.ktorswaggerui.dsl.OpenApiRoute
import io.github.smiley4.ktorswaggerui.specbuilder.ComponentsContext
import io.github.smiley4.ktorswaggerui.specbuilder.OApiPathBuilder
import io.github.smiley4.ktorswaggerui.specbuilder.RouteMeta
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpMethod
import io.swagger.v3.oas.models.Operation
import io.swagger.v3.oas.models.PathItem

class PathMethodsTest : StringSpec({

    val slots: Map<HttpMethod, (PathItem) -> Operation?> = mapOf(
        HttpMethod.Get to { it.get },
        HttpMethod.Post to { it.post },
        HttpMethod.Put to { it.put },
        HttpMethod.Patch to { it.patch },
        HttpMethod.Delete to { it.delete },
        HttpMethod.Head to { it.head },
        HttpMethod.Options to { it.options },
    )

    "puts the operation of every http method into its own slot" {
        slots.forEach { (method, slot) ->
            // Arrange
            val route = route(method, "/items")

            // Act
            val item = OApiPathBuilder().build(route, ComponentsContext.NOOP, SwaggerUIPluginConfig()).second

            // Assert
            slot(item).shouldNotBeNull()
            slots.filterKeys { it != method }.values.forEach { other -> other(item).shouldBeNull() }
        }
    }

    "uses the path of the route as key" {
        // Arrange
        val route = route(HttpMethod.Get, "/items/{id}")

        // Act
        val path = OApiPathBuilder().build(route, ComponentsContext.NOOP, SwaggerUIPluginConfig()).first

        // Assert
        path shouldBe "/items/{id}"
    }

    "maps the deprecated flag" {
        // Arrange
        val route = route(HttpMethod.Get, "/items") { deprecated = true }

        // Act
        val operation = OApiPathBuilder().build(route, ComponentsContext.NOOP, SwaggerUIPluginConfig()).second.get

        // Assert
        operation.deprecated shouldBe true
    }

    "route without tags and generator has no tags" {
        // Arrange
        val route = route(HttpMethod.Get, "/items")

        // Act
        val operation = OApiPathBuilder().build(route, ComponentsContext.NOOP, SwaggerUIPluginConfig()).second.get

        // Assert
        operation.tags.shouldBeEmpty()
    }

    "generated tag is added after the declared tags" {
        // Arrange
        val route = route(HttpMethod.Get, "/shop/items") { tags = listOf("declared") }
        val config = SwaggerUIPluginConfig().apply { automaticTagGenerator = { url -> url.first() } }

        // Act
        val operation = OApiPathBuilder().build(route, ComponentsContext.NOOP, config).second.get

        // Assert
        operation.tags shouldContainExactly listOf("declared", "shop")
    }

    "tag generator receives the non-empty path segments" {
        // Arrange
        val route = route(HttpMethod.Get, "/shop//items/")
        val received = mutableListOf<List<String>>()
        val config = SwaggerUIPluginConfig().apply {
            automaticTagGenerator = { url ->
                received += url
                null
            }
        }

        // Act
        OApiPathBuilder().build(route, ComponentsContext.NOOP, config)

        // Assert
        received shouldContainExactly listOf(listOf("shop", "items"))
    }

    "tag generator returning null adds no tag" {
        // Arrange
        val route = route(HttpMethod.Get, "/items") { tags = listOf("declared") }
        val config = SwaggerUIPluginConfig().apply { automaticTagGenerator = { null } }

        // Act
        val operation = OApiPathBuilder().build(route, ComponentsContext.NOOP, config).second.get

        // Assert
        operation.tags shouldContainExactly listOf("declared")
    }

    "protected route without any scheme has no security requirement" {
        // Arrange
        val route = route(HttpMethod.Get, "/items", protected = true)

        // Act
        val operation = OApiPathBuilder().build(route, ComponentsContext.NOOP, SwaggerUIPluginConfig()).second.get

        // Assert
        operation.security.shouldBeNull()
    }

}) {

    companion object {

        private fun route(
            method: HttpMethod,
            path: String,
            protected: Boolean = false,
            builder: OpenApiRoute.() -> Unit = {}
        ) = RouteMeta(method = method, path = path, documentation = OpenApiRoute().apply(builder), protected = protected)

    }
}
