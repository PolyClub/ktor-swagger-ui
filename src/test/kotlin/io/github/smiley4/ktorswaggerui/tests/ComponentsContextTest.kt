package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.captureType
import io.github.smiley4.ktorswaggerui.dsl.OpenApiExample
import io.github.smiley4.ktorswaggerui.specbuilder.ComponentsContext
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.maps.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.swagger.v3.oas.models.media.Schema

class ComponentsContextTest : StringSpec({

    "schema is stored and referenced by its id" {
        // Arrange
        val context = context(schemasInComponents = true)
        val schema = Schema<Any>().apply { type = "object" }

        // Act
        val reference = context.addSchema("Pet", schema)

        // Assert
        reference.`$ref` shouldBe "#/components/schemas/Pet"
        context.schemas["Pet"] shouldBeSameInstanceAs schema
    }

    "schema with a known id does not replace the stored one" {
        // Arrange
        val context = context(schemasInComponents = true)
        val first = Schema<Any>().apply { type = "object" }
        val second = Schema<Any>().apply { type = "string" }

        // Act
        context.addSchema("Pet", first)
        val reference = context.addSchema("Pet", second)

        // Assert
        reference.`$ref` shouldBe "#/components/schemas/Pet"
        context.schemas shouldHaveSize 1
        context.schemas["Pet"] shouldBeSameInstanceAs first
    }

    "schema is returned unchanged when schemas are not in the components" {
        // Arrange
        val context = context(schemasInComponents = false)
        val schema = Schema<Any>().apply { type = "object" }

        // Act
        val result = context.addSchema("Pet", schema)

        // Assert
        result shouldBeSameInstanceAs schema
        context.schemas.shouldBeEmpty()
    }

    "schema id of a class is its simple name" {
        // Arrange
        val context = context(schemasInComponents = true)

        // Act
        val reference = context.addSchema(captureType<Dog>(), Schema<Any>())

        // Assert
        reference.`$ref` shouldBe "#/components/schemas/Dog"
    }

    "schema id of a class is its canonical name when requested" {
        // Arrange
        val context = context(schemasInComponents = true, canonicalNameObjectRefs = true)

        // Act
        val reference = context.addSchema(captureType<Dog>(), Schema<Any>())

        // Assert
        reference.`$ref` shouldBe "#/components/schemas/" + Dog::class.java.canonicalName
    }

    "schema id of a generic type includes its type argument" {
        // Arrange
        val context = context(schemasInComponents = true)

        // Act
        val reference = context.addSchema(captureType<List<Dog>>(), Schema<Any>())

        // Assert
        reference.`$ref` shouldBe "#/components/schemas/List<Dog>"
    }

    "schema id of a generic type with a wildcard argument uses the upper bound" {
        // Arrange
        val context = context(schemasInComponents = true)

        // Act
        val reference = context.addSchema(captureType<List<Animal>>(), Schema<Any>())

        // Assert
        reference.`$ref` shouldBe "#/components/schemas/List<Animal>"
    }

    "array schema is returned unchanged when schemas are not in the components" {
        // Arrange
        val context = context(schemasInComponents = false)
        val schema = Schema<Any>().apply { type = "array" }

        // Act
        val result = context.addArraySchema(captureType<List<Dog>>(), schema)

        // Assert
        result shouldBeSameInstanceAs schema
        context.schemas.shouldBeEmpty()
    }

    "array schema only stores the element type in the components" {
        // Arrange
        val context = context(schemasInComponents = true)
        val element = Schema<Any>().apply { type = "object" }
        val schema = Schema<Any>().apply {
            type = "array"
            items = element
        }

        // Act
        val result = context.addArraySchema(captureType<List<Dog>>(), schema)

        // Assert
        result.type shouldBe "array"
        result.items.`$ref` shouldBe "#/components/schemas/Dog"
        context.schemas shouldHaveSize 1
        context.schemas["Dog"] shouldBeSameInstanceAs element
    }

    "example is stored and referenced by its name" {
        // Arrange
        val context = context(examplesInComponents = true)

        // Act
        val reference = context.addExample("Sample", OpenApiExample("value"))

        // Assert
        reference shouldBe "#/components/examples/Sample"
        context.examples shouldHaveSize 1
    }

    "identical example with a known name is stored only once" {
        // Arrange
        val context = context(examplesInComponents = true)

        // Act
        val first = context.addExample("Sample", OpenApiExample("value").apply { summary = "s"; description = "d" })
        val second = context.addExample("Sample", OpenApiExample("value").apply { summary = "s"; description = "d" })

        // Assert
        second shouldBe first
        context.examples shouldHaveSize 1
    }

    "example with a known name and another summary gets its own entry" {
        // Arrange
        val context = context(examplesInComponents = true)

        // Act
        val first = context.addExample("Sample", OpenApiExample("value").apply { summary = "one" })
        val second = context.addExample("Sample", OpenApiExample("value").apply { summary = "two" })

        // Assert
        (second == first) shouldBe false
        context.examples shouldHaveSize 2
    }

    "example with a known name and another description gets its own entry" {
        // Arrange
        val context = context(examplesInComponents = true)

        // Act
        val first = context.addExample("Sample", OpenApiExample("value").apply { description = "one" })
        val second = context.addExample("Sample", OpenApiExample("value").apply { description = "two" })

        // Assert
        (second == first) shouldBe false
        context.examples shouldHaveSize 2
    }

    "noop context does not keep schemas or examples" {
        // Arrange
        val context = ComponentsContext.NOOP
        val schema = Schema<Any>()

        // Act
        val result = context.addSchema("Pet", schema)

        // Assert
        result shouldBeSameInstanceAs schema
        context.schemas.shouldBeEmpty()
        context.examples.shouldBeEmpty()
    }

}) {

    companion object {

        open class Animal

        class Dog : Animal()

        private fun context(
            schemasInComponents: Boolean = false,
            examplesInComponents: Boolean = false,
            canonicalNameObjectRefs: Boolean = false
        ) = ComponentsContext(
            schemasInComponents = schemasInComponents,
            schemas = mutableMapOf(),
            examplesInComponents = examplesInComponents,
            examples = mutableMapOf(),
            canonicalNameObjectRefs = canonicalNameObjectRefs
        )

    }
}
