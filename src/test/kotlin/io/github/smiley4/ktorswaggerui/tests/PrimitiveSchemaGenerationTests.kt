package io.github.smiley4.ktorswaggerui.tests

import io.github.smiley4.ktorswaggerui.SwaggerUIPluginConfig
import io.github.smiley4.ktorswaggerui.captureType
import io.github.smiley4.ktorswaggerui.specbuilder.ComponentsContext
import io.kotest.core.spec.style.StringSpec
import java.math.BigDecimal

class PrimitiveSchemaGenerationTests : StringSpec({

    "generate schema for byte" {
        getOApiSchemaBuilder().build(captureType<Byte>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "integer"
            description = "kotlin.Byte"
            nullable = false
            minimum = BigDecimal.valueOf(-128)
            maximum = BigDecimal.valueOf(127)
        }
    }

    "generate schema for unsigned byte" {
        getOApiSchemaBuilder().build(captureType<UByte>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "integer"
            description = "kotlin.UByte"
            nullable = false
            minimum = BigDecimal.valueOf(0)
            maximum = BigDecimal.valueOf(255)
        }
    }

    "generate schema for short" {
        getOApiSchemaBuilder().build(captureType<Short>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "integer"
            description = "kotlin.Short"
            nullable = false
            minimum = BigDecimal.valueOf(-32768)
            maximum = BigDecimal.valueOf(32767)
        }
    }

    "generate schema for unsigned short" {
        getOApiSchemaBuilder().build(captureType<UShort>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "integer"
            description = "kotlin.UShort"
            nullable = false
            minimum = BigDecimal.valueOf(0)
            maximum = BigDecimal.valueOf(65535)
        }
    }

    "generate schema for integer" {
        getOApiSchemaBuilder().build(captureType<Int>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "integer"
            description = "kotlin.Int"
            nullable = false
            format = "int32"
            minimum = Int.MIN_VALUE.toBigDecimal()
            maximum = Int.MAX_VALUE.toBigDecimal()
        }
    }

    "generate schema for unsigned integer" {
        getOApiSchemaBuilder().build(captureType<UInt>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "integer"
            description = "kotlin.UInt"
            nullable = false
            minimum = BigDecimal.valueOf(0)
            maximum = BigDecimal.valueOf(4294967295)
        }
    }

    "generate schema for long" {
        getOApiSchemaBuilder().build(captureType<Long>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "integer"
            description = "kotlin.Long"
            nullable = false
            format = "int64"
            minimum = Long.MIN_VALUE.toBigDecimal()
            maximum = Long.MAX_VALUE.toBigDecimal()
        }
    }

    "generate schema for unsigned long" {
        getOApiSchemaBuilder().build(captureType<ULong>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "integer"
            description = "kotlin.ULong"
            nullable = false
            minimum = BigDecimal.valueOf(0)
            maximum = BigDecimal("18446744073709551615")
        }
    }

    "generate schema for float" {
        getOApiSchemaBuilder().build(captureType<Float>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "number"
            description = "kotlin.Float"
            nullable = false
            format = "float"
        }
    }

    "generate schema for double" {
        getOApiSchemaBuilder().build(captureType<Double>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "number"
            description = "kotlin.Double"
            nullable = false
            format = "double"
        }
    }

    "generate schema for character" {
        getOApiSchemaBuilder().build(captureType<Char>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "string"
            description = "kotlin.Char"
            nullable = false
            minLength = 1
            maxLength = 1
        }
    }

    "generate schema for string" {
        getOApiSchemaBuilder().build(captureType<String>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "string"
            description = "kotlin.String"
            nullable = false
        }
    }

    "generate schema for boolean" {
        getOApiSchemaBuilder().build(captureType<Boolean>(), ComponentsContext.NOOP, SwaggerUIPluginConfig()) shouldBeSchema {
            type = "boolean"
            description = "kotlin.Boolean"
            nullable = false
        }
    }

})
