# 0002 - Java 25 and Spring Boot 4.1

- **Status:** Accepted
- **Date:** 2026-11-11

## Context
At setup time (Nov 2026): Spring Boot **4.1.2** is the current release and the 3.x line is out of open-source support; **Java 25** is the current LTS of the JDK.

## Decision
Use **Java 25** and **Spring Boot 4.1** (Maven, Spring Boot starter parent).

## Alternatives considered
- **Java 21 + Spring Boot 3.5** - closest to what many companies run today, but 3.x is end-of-OSS-support; new code should not start on an unsupported line.
- **Java 21 + Spring Boot 4.1** - also valid, but it gives up the newer LTS for no benefit here.

## Consequences
- Boot 4 differs from Boot 3 in several places (modularised starters such as `spring-boot-starter-webmvc`, Spring Framework 7, Jackson 3, JSpecify null-safety, HTTP API versioning).
- Some tutorials and Stack Overflow answers target Boot 3; check APIs against the 4.x docs.
- Spring Cloud Gateway needs a Spring Cloud release train compatible with Boot 4.1 - check before adding it.
