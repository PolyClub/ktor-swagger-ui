# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Versions of this fork are the upstream version plus the `-polyclub.N` suffix.

## [Unreleased]

## [1.2.0-polyclub.1] - 2026-12-31

### Added

- Publishing to Nexus.
- Unit tests for the route collector, Swagger UI, builders and generated spec. The upstream tests run again.

### Changed

- Kotlin 2.3.0 and a Gradle version catalog.

### Fixed

- The published JVM variant targets Java 8.
- Numeric, file and array schemas.
- The `explode` flag of a parameter no longer ends up in its example.
- Multipart parts with a custom schema are no longer dropped from the spec.

## [25.03.07] - 2025-03-07

First tag of this fork. It used the date as its version.

### Added

- Schemas built from the `kotlinx.serialization` `SerialDescriptor`.
- Flag to mark an endpoint as deprecated.
- GitHub workflow.

### Changed

- Updated dependencies.

## [1.2.0] - 2023-01-25

Last upstream version merged into this fork, released by [SMILEY4](https://github.com/SMILEY4/ktor-openapi-tools). See the upstream project for this and earlier versions.

[Unreleased]: https://github.com/PolyClub/ktor-swagger-ui/compare/57b53840a07d8ea59569e7f861ab99ee52cb671c...develop
[1.2.0-polyclub.1]: https://github.com/PolyClub/ktor-swagger-ui/compare/25.03.07...57b53840a07d8ea59569e7f861ab99ee52cb671c
[25.03.07]: https://github.com/PolyClub/ktor-swagger-ui/compare/e2d00e01a04ec56c19b1101fcabc858c3c1c5c20...25.03.07
[1.2.0]: https://github.com/PolyClub/ktor-swagger-ui/commits/e2d00e01a04ec56c19b1101fcabc858c3c1c5c20
