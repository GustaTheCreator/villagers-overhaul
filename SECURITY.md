# Security Policy

## Supported versions

| Version | Supported |
| ------- | --------- |
| 0.1.x   | yes       |

## Reporting a vulnerability

Use GitHub's private vulnerability reporting ("Report a vulnerability" under the repository's Security tab). Please do not open a public issue for a vulnerability.

This is a hobby project maintained by one person: expect a first reply within about a week.

## Dependency alerts

The mod jar contains only this project's classes. The Dependabot alerts on the repository (Netty, Log4j, Guava, LZ4, Gradle...) come from libraries that Minecraft and NeoForge pin in the development environment; they are not bundled in the released mod.
