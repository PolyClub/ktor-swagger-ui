package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.github.smiley4.ktorswaggerui.dsl.AuthScheme
import io.github.smiley4.ktorswaggerui.dsl.AuthType
import io.github.smiley4.ktorswaggerui.dsl.SwaggerUiSort
import io.github.smiley4.ktorswaggerui.dsl.SwaggerUiSyntaxHighlight
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class PluginConfigTest : StringSpec({

    "has sensible defaults" {
        // Arrange
        val config = SwaggerUIPluginConfig()

        // Act
        val swagger = config.getSwaggerUI()

        // Assert
        config.defaultSecuritySchemeName.shouldBeNull()
        config.automaticTagGenerator.shouldBeNull()
        config.pathFilter.shouldBeNull()
        config.getDefaultUnauthorizedResponse().shouldBeNull()
        config.schemasInComponentSection shouldBe false
        config.examplesInComponentSection shouldBe false
        config.canonicalNameObjectRefs shouldBe false
        config.getServers().shouldBeEmpty()
        config.getTags().shouldBeEmpty()
        config.getSecuritySchemes().shouldBeEmpty()
        swagger.swaggerUrl shouldBe "swagger-ui"
        swagger.forwardRoot shouldBe false
        swagger.authentication.shouldBeNull()
        swagger.getSpecValidatorUrl().shouldBeNull()
        swagger.displayOperationId shouldBe false
        swagger.showTagFilterInput shouldBe false
        swagger.sort shouldBe SwaggerUiSort.NONE
        swagger.syntaxHighlight shouldBe SwaggerUiSyntaxHighlight.AGATE
    }

    "default unauthorized response uses the 401 status code" {
        // Arrange
        val config = SwaggerUIPluginConfig()

        // Act
        config.defaultUnauthorizedResponse { description = "not allowed" }

        // Assert
        config.getDefaultUnauthorizedResponse().shouldNotBeNull().let {
            it.statusCode shouldBe "401"
            it.description shouldBe "not allowed"
        }
    }

    "collects every server in order" {
        // Arrange
        val config = SwaggerUIPluginConfig()

        // Act
        config.server { url = "https://a.example.com" }
        config.server { url = "https://b.example.com" }

        // Assert
        config.getServers().map { it.url } shouldContainExactly listOf("https://a.example.com", "https://b.example.com")
    }

    "collects every tag in order" {
        // Arrange
        val config = SwaggerUIPluginConfig()

        // Act
        config.tag("first") { description = "one" }
        config.tag("second") { description = "two" }

        // Assert
        config.getTags().map { it.name to it.description } shouldContainExactly listOf("first" to "one", "second" to "two")
    }

    "collects every security scheme in order" {
        // Arrange
        val config = SwaggerUIPluginConfig()

        // Act
        config.securityScheme("basic") {
            type = AuthType.HTTP
            scheme = AuthScheme.BASIC
        }
        config.securityScheme("bearer") {
            type = AuthType.HTTP
            scheme = AuthScheme.BEARER
        }

        // Assert
        config.getSecuritySchemes().map { it.name } shouldContainExactly listOf("basic", "bearer")
    }

    "info replaces the previous info" {
        // Arrange
        val config = SwaggerUIPluginConfig()

        // Act
        config.info { title = "first" }
        config.info { version = "2" }

        // Assert
        config.getInfo().title shouldNotBe "first"
        config.getInfo().version shouldBe "2"
    }

    "swagger block replaces the previous swagger configuration" {
        // Arrange
        val config = SwaggerUIPluginConfig()

        // Act
        config.swagger { swaggerUrl = "first" }
        config.swagger { forwardRoot = true }

        // Assert
        config.getSwaggerUI().swaggerUrl shouldBe "swagger-ui"
        config.getSwaggerUI().forwardRoot shouldBe true
    }

    "spec validator can be configured and disabled" {
        // Arrange
        val config = SwaggerUIPluginConfig()

        // Act
        config.swagger { specValidator("https://validator.example.com") }
        val configured = config.getSwaggerUI().getSpecValidatorUrl()
        config.swagger { onlineSpecValidator() }
        val online = config.getSwaggerUI().getSpecValidatorUrl()
        config.swagger {
            onlineSpecValidator()
            disableSpecValidator()
        }
        val disabled = config.getSwaggerUI().getSpecValidatorUrl()

        // Assert
        configured shouldBe "https://validator.example.com"
        online shouldBe "https://validator.swagger.io/validator"
        disabled.shouldBeNull()
    }

    "sort and syntax highlight expose their swagger ui values" {
        // Arrange
        val sorts = SwaggerUiSort.values().associate { it to it.value }
        val themes = SwaggerUiSyntaxHighlight.values().associate { it to it.value }

        // Act & Assert
        sorts shouldBe mapOf(
            SwaggerUiSort.NONE to "undefined",
            SwaggerUiSort.ALPHANUMERICALLY to "alpha",
            SwaggerUiSort.HTTP_METHOD to "method",
        )
        themes shouldBe mapOf(
            SwaggerUiSyntaxHighlight.AGATE to "agate",
            SwaggerUiSyntaxHighlight.ARTA to "arta",
            SwaggerUiSyntaxHighlight.MONOKAI to "monokai",
            SwaggerUiSyntaxHighlight.NORD to "nord",
            SwaggerUiSyntaxHighlight.OBSIDIAN to "obsidian",
            SwaggerUiSyntaxHighlight.TOMORROW_NIGHT to "tomorrow-night",
        )
    }

})
