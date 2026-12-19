package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.dsl.OpenIdOAuthFlows
import io.github.smiley4.ktorswaggerui.specbuilder.OApiOAuthFlowsBuilder
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class OAuthFlowsObjectTest : StringSpec({

    "builds no flows when none are configured" {
        // Arrange
        val flows = OpenIdOAuthFlows()

        // Act
        val built = OApiOAuthFlowsBuilder().build(flows)

        // Assert
        built.implicit.shouldBeNull()
        built.password.shouldBeNull()
        built.clientCredentials.shouldBeNull()
        built.authorizationCode.shouldBeNull()
    }

    "builds only the configured flows" {
        // Arrange
        val flows = OpenIdOAuthFlows().apply {
            clientCredentials { tokenUrl = "https://auth.example.com/token" }
        }

        // Act
        val built = OApiOAuthFlowsBuilder().build(flows)

        // Assert
        built.clientCredentials.shouldNotBeNull()
        built.implicit.shouldBeNull()
        built.password.shouldBeNull()
        built.authorizationCode.shouldBeNull()
    }

    "maps every flow to its own slot" {
        // Arrange
        val flows = OpenIdOAuthFlows().apply {
            implicit { authorizationUrl = "implicit" }
            password { tokenUrl = "password" }
            clientCredentials { tokenUrl = "clientCredentials" }
            authorizationCode { authorizationUrl = "authorizationCode" }
        }

        // Act
        val built = OApiOAuthFlowsBuilder().build(flows)

        // Assert
        built.implicit.authorizationUrl shouldBe "implicit"
        built.password.tokenUrl shouldBe "password"
        built.clientCredentials.tokenUrl shouldBe "clientCredentials"
        built.authorizationCode.authorizationUrl shouldBe "authorizationCode"
    }

    "maps the urls and scopes of a flow" {
        // Arrange
        val flows = OpenIdOAuthFlows().apply {
            authorizationCode {
                authorizationUrl = "https://auth.example.com/authorize"
                tokenUrl = "https://auth.example.com/token"
                refreshUrl = "https://auth.example.com/refresh"
                scopes = mapOf("read" to "Read access", "write" to "Write access")
            }
        }

        // Act
        val flow = OApiOAuthFlowsBuilder().build(flows).authorizationCode

        // Assert
        flow.authorizationUrl shouldBe "https://auth.example.com/authorize"
        flow.tokenUrl shouldBe "https://auth.example.com/token"
        flow.refreshUrl shouldBe "https://auth.example.com/refresh"
        flow.scopes["read"] shouldBe "Read access"
        flow.scopes["write"] shouldBe "Write access"
    }

    "flow without scopes has no scope map" {
        // Arrange
        val flows = OpenIdOAuthFlows().apply { implicit { authorizationUrl = "implicit" } }

        // Act
        val flow = OApiOAuthFlowsBuilder().build(flows).implicit

        // Assert
        flow.scopes.shouldBeNull()
    }

})
